package com.uxplima.uxmessentials.commandcontrol.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.commandcontrol.domain.CommandControlMessageKey;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandRateLimiter;
import com.uxplima.uxmessentials.commandcontrol.domain.CommandWindow;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandSpamListener implements Listener {

    private final Supplier<CommandRateLimiter> limiter;
    private final String bypassPermission;
    private final Messages messages;
    private final MessageSink sink;
    private final LongSupplier clock;
    private final Map<UUID, CommandWindow> windows = new ConcurrentHashMap<>();

    public CommandSpamListener(
            Supplier<CommandRateLimiter> limiter, String bypassPermission, Messages messages, MessageSink sink) {
        this(limiter, bypassPermission, messages, sink, System::currentTimeMillis);
    }

    CommandSpamListener(
            Supplier<CommandRateLimiter> limiter,
            String bypassPermission,
            Messages messages,
            MessageSink sink,
            LongSupplier clock) {
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        if (bypassPermission == null || bypassPermission.isBlank()) {
            throw new IllegalArgumentException("bypassPermission must be non-blank");
        }
        this.bypassPermission = bypassPermission;
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        CommandRateLimiter rules = limiter.get();
        if (!rules.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission(bypassPermission)) {
            return;
        }
        if (recordAndCheck(rules, player.getUniqueId())) {
            applyAction(rules, event, player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        windows.remove(event.getPlayer().getUniqueId());
    }

    private boolean recordAndCheck(CommandRateLimiter rules, UUID player) {
        long now = clock.getAsLong();
        boolean[] tripped = {false};
        windows.compute(player, (uuid, previous) -> {
            CommandRateLimiter.Evaluation evaluation = rules.evaluate(previous, now);
            tripped[0] = evaluation.tripped();
            return evaluation.window();
        });
        return tripped[0];
    }

    private void applyAction(CommandRateLimiter rules, PlayerCommandPreprocessEvent event, Player player) {
        PlayerRef who = BukkitRefs.toRef(player);
        switch (rules.action()) {
            case KICK -> player.kick(render(who, CommandControlMessageKey.COMMANDCONTROL_SPAM_KICK));
            case BLOCK -> {
                event.setCancelled(true);
                sink.deliver(
                        who, messages.resolve(who, CommandControlMessageKey.COMMANDCONTROL_SPAM_BLOCKED, Map.of()));
            }
            case WARN ->
                sink.deliver(who, messages.resolve(who, CommandControlMessageKey.COMMANDCONTROL_SPAM_WARN, Map.of()));
        }
    }

    private Component render(PlayerRef who, CommandControlMessageKey key) {
        return StyledText.render(messages.resolve(who, key, Map.of()));
    }
}
