package com.uxplima.uxmessentials.messaging.application;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.messaging.application.port.MessagingNetwork;
import com.uxplima.uxmessentials.messaging.application.port.ReplyRoutingStore;
import com.uxplima.uxmessentials.messaging.application.port.VanishVisibility;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.messaging.domain.MessagingError;
import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class RelayPrivateMessage {

    static final Duration ANSWER_TIMEOUT = Duration.ofSeconds(5);

    private final SendMessage sendMessage;
    private final ReplyRoutingStore replyRouting;
    private final VanishVisibility vanish;
    private final NetworkPresence presence;
    private final MessagingNetwork network;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final BooleanSupplier steppedBack;
    private final Map<UUID, RemoteMessage> awaitingAnswer = new ConcurrentHashMap<>();
    private final Map<UUID, RemoteMessage> overdue = new ConcurrentHashMap<>();
    private final RecentIds requests = new RecentIds();
    private final RecentIds answers = new RecentIds();

    public RelayPrivateMessage(
            SendMessage sendMessage,
            ReplyRoutingStore replyRouting,
            VanishVisibility vanish,
            NetworkPresence presence,
            MessagingNetwork network,
            Notifier notifier,
            Scheduler scheduler,
            BooleanSupplier steppedBack) {
        this.sendMessage = Objects.requireNonNull(sendMessage, "sendMessage");
        this.replyRouting = Objects.requireNonNull(replyRouting, "replyRouting");
        this.vanish = Objects.requireNonNull(vanish, "vanish");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.network = Objects.requireNonNull(network, "network");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.steppedBack = Objects.requireNonNull(steppedBack, "steppedBack");
    }

    public Optional<OnlinePlayer> elsewhere(String name) {
        Objects.requireNonNull(name, "name");
        return presence.findByName(name).filter(this::notHere);
    }

    public Optional<OnlinePlayer> elsewhere(UUID player) {
        Objects.requireNonNull(player, "player");
        return presence.find(player).filter(this::notHere);
    }

    public void send(PlayerRef sender, OnlinePlayer target, MessageBody body) {
        route(sender, target, body, false);
    }

    public void reply(PlayerRef sender, OnlinePlayer target, MessageBody body) {
        route(sender, target, body, true);
    }

    private void route(PlayerRef sender, OnlinePlayer target, MessageBody body, boolean reply) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(body, "body");
        if (vanish.isHiddenFrom(sender, target.player())) {
            hidden(sender, target.player(), body, reply);
            return;
        }
        if (sendMessage.refusedMuted(sender)) {
            return;
        }
        RemoteMessage message = new RemoteMessage(
                UUID.randomUUID(), sender, vanish.seeLevel(sender), target.player(), target.server(), body, reply);
        awaitingAnswer.put(message.id(), message);
        network.send(message);
        scheduler.asyncAfter(ANSWER_TIMEOUT, () -> giveUp(message.id()));
    }

    private void hidden(PlayerRef sender, PlayerRef target, MessageBody body, boolean reply) {
        if (reply) {
            replyOffline(sender, target, body);
        } else {
            sendMessage.send(sender, target, body, false);
        }
    }

    public void receive(RemoteMessage message) {
        Objects.requireNonNull(message, "message");
        if (!message.targetServer().equals(presence.localServer()) || !requests.firstTime(message.id())) {
            return;
        }
        if (steppedBack.getAsBoolean()) {
            network.answer(RemoteAnswer.to(message, RemoteOutcome.OFFLINE));
            return;
        }
        scheduler.onEntity(
                message.target(),
                () -> network.answer(deliverHere(message)),
                () -> network.answer(RemoteAnswer.to(message, RemoteOutcome.OFFLINE)));
    }

    private RemoteAnswer deliverHere(RemoteMessage message) {
        if (vanish.isHiddenHereFrom(message.sender(), message.senderSeeLevel(), message.target())) {
            return RemoteAnswer.to(message, RemoteOutcome.OFFLINE);
        }
        return sendMessage.receive(message, replyRouting.acceptsReplies(message.target()));
    }

    public void receive(RemoteAnswer answer) {
        Objects.requireNonNull(answer, "answer");
        if (!answers.firstTime(answer.id())) {
            return;
        }
        RemoteMessage sent = awaitingAnswer.remove(answer.id());
        boolean late = false;
        if (sent == null) {
            sent = overdue.remove(answer.id());
            late = sent != null;
        }
        if (sent == null) {
            scheduler.onGlobal(() -> sendMessage.observe(answer));
            return;
        }
        if (answer.outcome() == RemoteOutcome.OFFLINE || answer.outcome() == RemoteOutcome.REPLIES_OFF) {
            if (!late) {
                concludeOffline(sent);
            }
            return;
        }
        RemoteMessage message = sent;
        scheduler.onEntity(
                message.sender(),
                () -> sendMessage.conclude(message, answer),
                () -> scheduler.onGlobal(() -> sendMessage.observe(answer)));
    }

    private void concludeOffline(RemoteMessage sent) {
        if (sent.reply()) {
            replyOffline(sent.sender(), sent.target(), sent.body());
        } else {
            scheduler.async(() -> sendMessage.offline(sent.sender(), sent.target(), sent.body()));
        }
    }

    private void replyOffline(PlayerRef sender, PlayerRef partner, MessageBody body) {
        if (sendMessage.leavesMail()) {
            scheduler.async(() -> sendMessage.replyOffline(sender, partner, body));
        } else {
            notifier.send(sender, MessagingError.NO_REPLY_TARGET.messageKey());
        }
    }

    private void giveUp(UUID id) {
        RemoteMessage waiting = awaitingAnswer.get(id);
        if (waiting == null) {
            return;
        }
        overdue.put(id, waiting);
        RemoteMessage sent = awaitingAnswer.remove(id);
        if (sent == null) {
            overdue.remove(id);
            return;
        }
        scheduler.asyncAfter(ANSWER_TIMEOUT, () -> overdue.remove(id));
        scheduler.onEntity(
                sent.sender(), () -> sendMessage.conclude(sent, RemoteAnswer.to(sent, RemoteOutcome.OFFLINE)));
    }

    private boolean notHere(OnlinePlayer player) {
        return !player.server().equals(presence.localServer());
    }
}
