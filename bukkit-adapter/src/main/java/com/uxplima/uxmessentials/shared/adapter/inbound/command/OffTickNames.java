package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OffTickNames {

    private final PlayerLookup lookup;
    private final Scheduler scheduler;
    private final CommandFeedback feedback;

    public OffTickNames(PlayerLookup lookup, Scheduler scheduler, CommandFeedback feedback) {
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
    }

    public void resolve(CommandSender sender, String name, MessageKey unknown, Consumer<PlayerRef> then) {
        Objects.requireNonNull(unknown, "unknown");
        resolve(sender, name, match -> feedback.send(sender, match.miss(unknown, Map.of("player", name))), then);
    }

    public void resolve(CommandSender sender, String name, Consumer<NameMatch> miss, Consumer<PlayerRef> then) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(miss, "miss");
        Objects.requireNonNull(then, "then");
        scheduler.async(() -> {
            NameMatch match = lookup.matchByName(name);
            Optional<PlayerRef> target = match.player();
            if (target.isPresent()) {
                then.accept(target.get());
                return;
            }
            onSenderThread(sender, () -> miss.accept(match));
        });
    }

    public void onSenderThread(CommandSender sender, Runnable task) {
        if (sender instanceof Player player) {
            scheduler.onEntity(BukkitRefs.toRef(player), task);
        } else {
            scheduler.onGlobal(task);
        }
    }
}
