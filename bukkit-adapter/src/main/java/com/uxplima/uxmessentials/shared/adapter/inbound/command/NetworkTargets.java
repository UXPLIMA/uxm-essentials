package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NetworkTargets {

    private final OffTickNames names;
    private final Scheduler scheduler;
    private final NetworkPresence presence;
    private final PlayerArgument.Visibility visibility;
    private final CommandFeedback feedback;

    public NetworkTargets(
            PlayerLookup lookup,
            Scheduler scheduler,
            NetworkPresence presence,
            PlayerArgument.Visibility visibility,
            CommandFeedback feedback) {
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.names = new OffTickNames(lookup, scheduler, feedback);
        this.presence = Objects.requireNonNull(presence, "presence");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
    }

    public void resolve(CommandSender sender, String name, MessageKey unknown, Consumer<PlayerRef> then) {
        names.resolve(sender, name, unknown, then);
    }

    public void resolveHere(CommandSourceStack source, String name, MessageKey unknown, Consumer<PlayerRef> here) {
        Objects.requireNonNull(here, "here");
        CommandSender sender = Sender.audience(source);
        names.resolve(
                sender,
                name,
                unknown,
                target -> names.onSenderThread(
                        sender,
                        () -> elsewhere(source, target)
                                .ifPresentOrElse(line -> feedback.send(sender, line), () -> here.accept(target))));
    }

    public Optional<MessageLine> elsewhere(CommandSourceStack source, PlayerRef target) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        return presence.find(target.uuid()).flatMap(online -> located(source, online));
    }

    public Optional<MessageLine> elsewhere(CommandSourceStack source, String name) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(name, "name");
        return presence.matchByName(name)
                .player()
                .flatMap(ref -> presence.find(ref.uuid()))
                .flatMap(online -> located(source, online));
    }

    public void onSenderThread(CommandSender sender, Runnable task) {
        names.onSenderThread(sender, task);
    }

    public void async(Runnable task) {
        scheduler.async(Objects.requireNonNull(task, "task"));
    }

    private Optional<MessageLine> located(CommandSourceStack source, OnlinePlayer online) {
        if (online.server().equals(presence.localServer()) || !visibility.mayLocate(source, online.player())) {
            return Optional.empty();
        }
        return Optional.of(new MessageLine(
                SharedMessageKey.COMMAND_TARGET_ELSEWHERE,
                Map.of("player", online.player().name(), "server", online.server())));
    }
}
