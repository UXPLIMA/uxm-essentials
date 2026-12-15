package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec;
import com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotTeleporter {

    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink messageSink;
    private final Logger log;

    public SnapshotTeleporter(Scheduler scheduler, Messages messages, MessageSink messageSink, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void teleport(PlayerRef staff, PlayerRef target, Snapshot snapshot) {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(snapshot, "snapshot");
        scheduler.onEntity(staff, () -> teleportOnThread(staff, target, snapshot));
    }

    private void teleportOnThread(PlayerRef staff, PlayerRef target, Snapshot snapshot) {
        Player live = Bukkit.getPlayer(staff.uuid());
        if (live == null || !live.isOnline()) {
            return;
        }
        Optional<Position> location =
                InventorySnapshotCodec.summarize(snapshot.contents()).location();
        if (location.isEmpty()) {
            notify(staff, InvrollbackMessageKey.INVROLLBACK_NO_LOCATION, Map.of("player", target.name()));
            return;
        }
        Position position = location.get();
        World world = Bukkit.getWorld(position.world().uid());
        if (world == null) {
            notify(
                    staff,
                    InvrollbackMessageKey.INVROLLBACK_WORLD_UNAVAILABLE,
                    Map.of("world", position.world().name()));
            return;
        }
        hop(live, BukkitRefs.toLocation(world, position));
        notify(
                staff,
                InvrollbackMessageKey.INVROLLBACK_TELEPORTED,
                Map.of(
                        "player", target.name(),
                        "cause", snapshot.cause().name(),
                        "location", SnapshotDisplay.label(position)));
    }

    private void hop(Player live, Location destination) {
        try {
            var ignored = live.teleportAsync(destination);
        } catch (RuntimeException failure) {
            log.warn("event=invrollback_teleport_dispatch_failed player={}", live.getName());
        }
    }

    private void notify(PlayerRef staff, MessageKey key, Map<String, String> placeholders) {
        messageSink.deliver(staff, messages.resolve(staff, key, placeholders));
    }
}
