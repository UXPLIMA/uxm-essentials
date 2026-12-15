package com.uxplima.uxmessentials.moderation.adapter.inbound.listener;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FreezeMoveListener implements Listener {

    private final Predicate<UUID> frozen;
    private final Messages messages;
    private final MessageSink sink;
    private final Clock clock;
    private final Duration noticeInterval;

    private final ConcurrentHashMap<UUID, Instant> told = new ConcurrentHashMap<>();

    public FreezeMoveListener(
            Predicate<UUID> frozen, Messages messages, MessageSink sink, Clock clock, Duration noticeInterval) {
        this.frozen = Objects.requireNonNull(frozen, "frozen");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.noticeInterval = Objects.requireNonNull(noticeInterval, "noticeInterval");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        UUID who = event.getPlayer().getUniqueId();
        if (!frozen.test(who)) {
            told.remove(who);
            return;
        }
        if (!movedBlock(event)) {
            return;
        }
        event.setCancelled(true);
        tell(event, who);
    }

    private void tell(PlayerMoveEvent event, UUID who) {
        if (noticeInterval.isZero()) {
            return;
        }
        Instant now = clock.instant();
        Instant last = told.get(who);
        if (last != null && now.isBefore(last.plus(noticeInterval))) {
            return;
        }
        told.put(who, now);
        PlayerRef viewer = BukkitRefs.toRef(event.getPlayer());
        sink.deliver(viewer, messages.resolve(viewer, ModerationMessageKey.FREEZE_BLOCKED, Map.of()));
    }

    private static boolean movedBlock(PlayerMoveEvent event) {
        var from = event.getFrom();
        var to = event.getTo();
        return from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ();
    }
}
