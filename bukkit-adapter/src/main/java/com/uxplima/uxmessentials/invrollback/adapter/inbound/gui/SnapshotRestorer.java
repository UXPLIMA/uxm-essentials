package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec;
import com.uxplima.uxmessentials.invrollback.application.RestoreSnapshot;
import com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;
import com.uxplima.uxmessentials.invrollback.domain.event.SnapshotRestored;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotRestorer {

    private final RestoreSnapshot restoreSnapshot;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink messageSink;
    private final Clock clock;
    private final DomainEventPublisher events;

    public SnapshotRestorer(
            RestoreSnapshot restoreSnapshot,
            Scheduler scheduler,
            Messages messages,
            MessageSink messageSink,
            Clock clock,
            DomainEventPublisher events) {
        this.restoreSnapshot = Objects.requireNonNull(restoreSnapshot, "restoreSnapshot");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.events = Objects.requireNonNull(events, "events");
    }

    public void restore(PlayerRef staff, PlayerRef target, SnapshotId id) {
        Objects.requireNonNull(staff, "staff");
        restore(target, id, true, outcome -> report(staff, target, outcome));
    }

    public void restore(PlayerRef target, SnapshotId id, Consumer<Outcome> whenDone) {
        restore(target, id, false, whenDone);
    }

    public void restoreOrKeep(PlayerRef target, SnapshotId id, Consumer<Outcome> whenDone) {
        restore(target, id, true, whenDone);
    }

    private void restore(PlayerRef target, SnapshotId id, boolean keepWhenAway, Consumer<Outcome> whenDone) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(whenDone, "whenDone");
        Runnable away = keepWhenAway
                ? () -> scheduler.async(() -> whenDone.accept(
                        restoreSnapshot.keepForNextJoin(target.uuid(), id).isPresent()
                                ? Outcome.KEPT
                                : Outcome.SNAPSHOT_GONE))
                : () -> whenDone.accept(Outcome.TARGET_OFFLINE);
        scheduler.onEntity(target, () -> readCurrentThenRestore(target, id, keepWhenAway, away, whenDone), away);
    }

    private void readCurrentThenRestore(
            PlayerRef target, SnapshotId id, boolean keepWhenAway, Runnable away, Consumer<Outcome> whenDone) {
        Optional<Player> live = live(target);
        if (live.isEmpty()) {
            away.run();
            return;
        }
        byte[] current = current(live.get());
        Instant now = clock.instant();
        scheduler.async(() -> {
            Optional<Snapshot> chosen = restoreSnapshot.restore(target.uuid(), id, current, now);
            if (chosen.isEmpty()) {
                whenDone.accept(Outcome.SNAPSHOT_GONE);
                return;
            }
            Snapshot snapshot = chosen.orElseThrow();
            Runnable left = keepWhenAway
                    ? () -> scheduler.async(() -> {
                        restoreSnapshot.keepAgain(target.uuid(), List.of(snapshot));
                        whenDone.accept(Outcome.KEPT);
                    })
                    : () -> whenDone.accept(Outcome.TARGET_OFFLINE);
            scheduler.onEntity(
                    target,
                    () -> {
                        if (apply(target, snapshot)) {
                            whenDone.accept(new Outcome.Restored(snapshot.cause()));
                        } else {
                            left.run();
                        }
                    },
                    left);
        });
    }

    public void applyKept(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        scheduler.async(() -> {
            List<Snapshot> kept = restoreSnapshot.takeKept(target.uuid());
            if (kept.isEmpty()) {
                return;
            }
            Runnable keepAgain = () -> scheduler.async(() -> restoreSnapshot.keepAgain(target.uuid(), kept));
            Snapshot newest = kept.get(kept.size() - 1);
            scheduler.onEntity(
                    target,
                    () -> {
                        Optional<Player> live = live(target);
                        if (live.isEmpty()) {
                            keepAgain.run();
                            return;
                        }
                        byte[] current = current(live.get());
                        Instant now = clock.instant();
                        scheduler.async(() -> {
                            restoreSnapshot.safetyCopy(target.uuid(), current, now);
                            scheduler.onEntity(
                                    target,
                                    () -> {
                                        if (!apply(target, newest)) {
                                            keepAgain.run();
                                        }
                                    },
                                    keepAgain);
                        });
                    },
                    keepAgain);
        });
    }

    private boolean apply(PlayerRef target, Snapshot snapshot) {
        Optional<Player> live = live(target);
        if (live.isEmpty()) {
            return false;
        }
        InventorySnapshotCodec.Decoded decoded = InventorySnapshotCodec.decode(snapshot.contents());
        live.get().getInventory().setContents(decoded.contents());
        if (decoded.enderChest().length > 0) {
            live.get().getEnderChest().setContents(decoded.enderChest());
        }
        events.publish(new SnapshotRestored(target, snapshot.id(), snapshot.cause(), snapshot.createdAt()));
        return true;
    }

    private static Optional<Player> live(PlayerRef target) {
        Player live = Bukkit.getPlayer(target.uuid());
        return live == null || !live.isOnline() ? Optional.empty() : Optional.of(live);
    }

    private static byte[] current(Player live) {
        return InventorySnapshotCodec.encode(
                live.getInventory().getContents(),
                live.getEnderChest().getContents(),
                BukkitRefs.toPosition(Objects.requireNonNull(live.getLocation(), "target location")));
    }

    private void report(PlayerRef staff, PlayerRef target, Outcome outcome) {
        if (outcome instanceof Outcome.Restored restored) {
            notify(
                    staff,
                    InvrollbackMessageKey.INVROLLBACK_RESTORED,
                    Map.of("player", target.name(), "cause", restored.cause().name()));
            return;
        }
        if (outcome instanceof Outcome.Kept) {
            notify(staff, InvrollbackMessageKey.INVROLLBACK_RESTORE_KEPT, Map.of("player", target.name()));
            return;
        }
        notify(staff, InvrollbackMessageKey.INVROLLBACK_PLAYER_NOT_FOUND, Map.of("player", target.name()));
    }

    private void notify(PlayerRef staff, MessageKey key, Map<String, String> placeholders) {
        messageSink.deliver(staff, messages.resolve(staff, key, placeholders));
    }

    public sealed interface Outcome {

        record Restored(SnapshotCause cause) implements Outcome {
            public Restored {
                Objects.requireNonNull(cause, "cause");
            }
        }

        Outcome TARGET_OFFLINE = new Missing();

        Outcome KEPT = new Kept();

        Outcome SNAPSHOT_GONE = new Gone();

        record Missing() implements Outcome {}

        record Gone() implements Outcome {}

        record Kept() implements Outcome {}
    }
}
