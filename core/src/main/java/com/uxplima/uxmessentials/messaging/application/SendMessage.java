package com.uxplima.uxmessentials.messaging.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.application.port.AfkStatus;
import com.uxplima.uxmessentials.messaging.application.port.ConversationStore;
import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.application.port.MessageDelivery;
import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.application.port.MessagingNetwork;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.messaging.application.port.SocialSpyStore;
import com.uxplima.uxmessentials.messaging.domain.IgnoreChannel;
import com.uxplima.uxmessentials.messaging.domain.LastConversation;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.messaging.domain.MessagingError;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.messaging.domain.event.PrivateMessageSent;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SendMessage {

    private final MessageDelivery delivery;
    private final IgnoreStore ignores;
    private final ConversationStore conversations;
    private final MessageToggleStore toggles;
    private final SocialSpyStore socialSpy;
    private final MessagingNetwork network;
    private final MutePolicy mute;
    private final AfkStatus afk;
    private final SendMail mail;
    private final boolean offlineToMail;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public SendMessage(
            MessageDelivery delivery,
            IgnoreStore ignores,
            ConversationStore conversations,
            MessageToggleStore toggles,
            SocialSpyStore socialSpy,
            MessagingNetwork network,
            MutePolicy mute,
            AfkStatus afk,
            SendMail mail,
            boolean offlineToMail,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.conversations = Objects.requireNonNull(conversations, "conversations");
        this.toggles = Objects.requireNonNull(toggles, "toggles");
        this.socialSpy = Objects.requireNonNull(socialSpy, "socialSpy");
        this.network = Objects.requireNonNull(network, "network");
        this.mute = Objects.requireNonNull(mute, "mute");
        this.afk = Objects.requireNonNull(afk, "afk");
        this.mail = Objects.requireNonNull(mail, "mail");
        this.offlineToMail = offlineToMail;
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, MessagingError> send(PlayerRef sender, PlayerRef target, MessageBody body) {
        return send(sender, target, body, true);
    }

    public Result<Unit, MessagingError> send(
            PlayerRef sender, PlayerRef target, MessageBody body, boolean targetOnline) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(body, "body");
        if (!targetOnline) {
            return offline(sender, target, body);
        }
        return deliver(sender, target, body);
    }

    Result<Unit, MessagingError> offline(PlayerRef sender, PlayerRef target, MessageBody body) {
        Optional<MessagingError> muted = MuteRefusal.of(mute.check(sender));
        if (muted.isPresent()) {
            return reject(sender, muted.get());
        }
        if (!offlineToMail) {
            return reject(sender, MessagingError.TARGET_OFFLINE);
        }
        notifier.send(sender, MessagingMessageKey.MSG_SENT_TO_MAIL, Map.of("player", target.name()));
        mail.fromMessage(sender, target, body);
        return Result.ok();
    }

    boolean leavesMail() {
        return offlineToMail;
    }

    Result<Unit, MessagingError> replyOffline(PlayerRef sender, PlayerRef partner, MessageBody body) {
        if (!offlineToMail) {
            return reject(sender, MessagingError.NO_REPLY_TARGET);
        }
        return offline(sender, partner, body);
    }

    Result<Unit, MessagingError> deliver(PlayerRef sender, PlayerRef target, MessageBody body) {
        Result<Unit, MessagingError> gate = gate(sender, target);
        if (gate.isErr()) {
            return reject(sender, gate.errorOrThrow());
        }
        if (ignores.load(target).blocks(sender, IgnoreChannel.MESSAGE)) {
            return silentlyDrop(sender, target, body);
        }
        dispatch(sender, target, body);
        return Result.ok();
    }

    private Result<Unit, MessagingError> gate(PlayerRef sender, PlayerRef target) {
        Optional<MessagingError> muted = MuteRefusal.of(mute.check(sender));
        if (muted.isPresent()) {
            return Result.err(muted.get());
        }
        if (sender.equals(target)) {
            return Result.err(MessagingError.SELF);
        }
        if (!toggles.acceptsMessages(target)) {
            return Result.err(MessagingError.TARGET_TOGGLED_OFF);
        }
        return Result.ok();
    }

    private void dispatch(PlayerRef sender, PlayerRef target, MessageBody body) {
        delivery.echoSent(sender, target, body);
        delivery.deliverMessage(sender, target, body);
        notifyIfAfk(sender, target);
        fanOutSpies(sender, target, body);
        showElsewhere(sender, target, body, RemoteOutcome.DELIVERED);
        rememberBothSides(sender, target);
        events.publish(new PrivateMessageSent(sender, target, body, clock.instant()));
    }

    private void notifyIfAfk(PlayerRef sender, PlayerRef target) {
        notifyAway(sender, target, afk.afkReasonOf(target));
    }

    private void notifyAway(PlayerRef sender, PlayerRef target, Optional<String> reason) {
        if (reason.isPresent()) {
            notifier.send(
                    sender,
                    MessagingMessageKey.MSG_TARGET_AFK,
                    Map.of("player", target.name(), "reason", reason.get()));
        }
    }

    private void fanOutSpies(PlayerRef sender, PlayerRef target, MessageBody body) {
        for (PlayerRef observer : socialSpy.observersOf(sender, target)) {
            if (!observer.equals(sender) && !observer.equals(target)) {
                delivery.deliverSpy(observer, sender, target, body);
            }
        }
    }

    private void showElsewhere(PlayerRef sender, PlayerRef target, MessageBody body, RemoteOutcome outcome) {
        network.answer(new RemoteAnswer(UUID.randomUUID(), outcome, sender, target, body, Optional.empty()));
    }

    private void rememberBothSides(PlayerRef sender, PlayerRef target) {
        java.time.Instant now = clock.instant();
        conversations.remember(sender, LastConversation.with(target, now));
        conversations.remember(target, LastConversation.with(sender, now));
    }

    boolean refusedMuted(PlayerRef sender) {
        Optional<MessagingError> muted = MuteRefusal.of(mute.check(sender));
        muted.ifPresent(error -> reject(sender, error));
        return muted.isPresent();
    }

    RemoteAnswer receive(RemoteMessage message, boolean acceptsReplies) {
        PlayerRef sender = message.sender();
        PlayerRef target = message.target();
        if (message.reply() && !acceptsReplies) {
            return RemoteAnswer.to(message, RemoteOutcome.REPLIES_OFF);
        }
        if (!toggles.acceptsMessages(target)) {
            return RemoteAnswer.to(message, RemoteOutcome.TOGGLED_OFF);
        }
        if (ignores.load(target).blocks(sender, IgnoreChannel.MESSAGE)) {
            fanOutSpies(sender, target, message.body());
            return RemoteAnswer.to(message, RemoteOutcome.IGNORED);
        }
        delivery.deliverMessage(sender, target, message.body());
        fanOutSpies(sender, target, message.body());
        conversations.remember(target, LastConversation.with(sender, clock.instant()));
        return new RemoteAnswer(
                message.id(), RemoteOutcome.DELIVERED, sender, target, message.body(), afk.afkReasonOf(target));
    }

    void conclude(RemoteMessage message, RemoteAnswer answer) {
        PlayerRef sender = message.sender();
        PlayerRef target = message.target();
        MessageBody body = message.body();
        switch (answer.outcome()) {
            case DELIVERED -> {
                delivery.echoSent(sender, target, body);
                notifyAway(sender, target, answer.afkReason());
                fanOutSpies(sender, target, body);
                conversations.remember(sender, LastConversation.with(target, clock.instant()));
                events.publish(new PrivateMessageSent(sender, target, body, clock.instant()));
            }
            case IGNORED -> {
                delivery.echoSent(sender, target, body);
                fanOutSpies(sender, target, body);
                conversations.remember(sender, LastConversation.with(target, clock.instant()));
            }
            case TOGGLED_OFF -> reject(sender, MessagingError.TARGET_TOGGLED_OFF);
            case REPLIES_OFF -> reject(sender, MessagingError.NO_REPLY_TARGET);
            case OFFLINE ->
                reject(sender, message.reply() ? MessagingError.NO_REPLY_TARGET : MessagingError.TARGET_OFFLINE);
        }
    }

    void observe(RemoteAnswer answer) {
        if (answer.outcome() == RemoteOutcome.DELIVERED || answer.outcome() == RemoteOutcome.IGNORED) {
            fanOutSpies(answer.sender(), answer.target(), answer.body());
        }
    }

    private Result<Unit, MessagingError> silentlyDrop(PlayerRef sender, PlayerRef target, MessageBody body) {
        delivery.echoSent(sender, target, body);
        fanOutSpies(sender, target, body);
        showElsewhere(sender, target, body, RemoteOutcome.IGNORED);
        conversations.remember(sender, LastConversation.with(target, clock.instant()));
        return Result.ok();
    }

    private Result<Unit, MessagingError> reject(PlayerRef sender, MessagingError error) {
        notifier.send(sender, error.messageKey());
        return Result.err(error);
    }
}
