package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class SecurityCommandSupport {

    protected final Scheduler scheduler;
    protected final Messages messages;
    private final MessageSink sink;
    private final CommandFeedback feedback;

    protected SecurityCommandSupport(Scheduler scheduler, Messages messages, MessageSink sink) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.feedback = new CommandFeedback(messages);
    }

    protected @Nullable Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
        return null;
    }

    protected PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    protected void reply(CommandSender sender, MessageKey key) {
        feedback.send(sender, key);
    }

    protected void unavailableOnFailure(PlayerRef who, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException failure) {
            notify(who, SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE);
            throw failure;
        }
    }

    protected void notify(PlayerRef viewer, MessageKey key) {
        notify(viewer, key, Map.of());
    }

    protected void notify(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        sink.deliver(viewer, messages.resolve(viewer, key, placeholders));
    }

    protected void notifySender(CommandSender sender, MessageKey key) {
        notifySender(sender, key, Map.of());
    }

    protected void notifySender(CommandSender sender, MessageKey key, Map<String, String> placeholders) {
        if (sender instanceof Player player) {
            notify(ref(player), key, placeholders);
            return;
        }
        PlayerRef viewer = CommandFeedback.refOf(sender);
        String rendered = messages.resolve(viewer, key, placeholders);
        scheduler.onGlobal(() -> feedback.sendRendered(sender, viewer, rendered));
    }
}
