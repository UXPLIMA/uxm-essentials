package com.uxplima.uxmessentials.teleport.adapter.inbound.listener;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.port.Warmups.CancelCause;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupHandle;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.domain.PendingTeleport;
import com.uxplima.uxmessentials.teleport.domain.WarmupCancelReason;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WarmupTracker {

    private final ConcurrentHashMap<UUID, Entry> pending = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Set<Object>> beginning = new ConcurrentHashMap<>();
    private final Set<UUID> gone = ConcurrentHashMap.newKeySet();

    public boolean arm(PlayerRef who, Object ticket, PendingTeleport warmup, WarmupHandle handle, Instant completesAt) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ticket, "ticket");
        Objects.requireNonNull(warmup, "warmup");
        Objects.requireNonNull(handle, "handle");
        Objects.requireNonNull(completesAt, "completesAt");
        if (handle.isComplete()) {
            return false;
        }
        AtomicBoolean armed = new AtomicBoolean();
        AtomicReference<@Nullable Entry> previous = new AtomicReference<>();
        beginning.computeIfPresent(who.uuid(), (id, tickets) -> {
            if (tickets.contains(ticket)) {
                armed.set(true);
                previous.set(pending.put(id, new Entry(warmup, handle, completesAt)));
            }
            return tickets;
        });
        replace(previous.get(), handle);
        return armed.get();
    }

    private static void replace(@Nullable Entry previous, WarmupHandle handle) {
        if (previous != null && previous.handle() != handle) {
            previous.handle().supersede();
        }
    }

    public void supersede(UUID who) {
        Entry previous = pending.remove(Objects.requireNonNull(who, "who"));
        if (previous != null) {
            previous.handle().supersede();
        }
    }

    public void supersede(UUID who, Object ticket) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ticket, "ticket");
        AtomicReference<@Nullable Entry> previous = new AtomicReference<>();
        beginning.computeIfPresent(who, (id, tickets) -> {
            if (tickets.contains(ticket)) {
                previous.set(pending.remove(id));
            }
            return tickets;
        });
        Entry stopped = previous.get();
        if (stopped != null) {
            stopped.handle().supersede();
        }
    }

    public Optional<Instant> completesAt(UUID who) {
        Objects.requireNonNull(who, "who");
        Entry entry = pending.get(who);
        return entry == null ? Optional.empty() : Optional.of(entry.completesAt());
    }

    public boolean isTracking(UUID who) {
        return pending.containsKey(Objects.requireNonNull(who, "who"));
    }

    public void onMove(UUID who, Position to) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(to, "to");
        reconcile(who, entry -> entry.warmup().onMovement(to));
    }

    public void onAction(UUID who, WarmupCancelReason reason) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(reason, "reason");
        reconcile(who, entry -> entry.warmup().onAction(reason));
    }

    public void quit(UUID who) {
        Objects.requireNonNull(who, "who");
        gone.add(who);
        beginning.remove(who);
        Entry previous = pending.remove(who);
        if (previous != null) {
            previous.handle().cancel(CancelCause.QUIT);
        }
    }

    public Object beginning(UUID who) {
        Objects.requireNonNull(who, "who");
        Object ticket = new Object();
        beginning.compute(who, (id, tickets) -> {
            if (gone.contains(id)) {
                return tickets;
            }
            Set<Object> held = tickets != null ? tickets : new HashSet<>();
            held.add(ticket);
            return held;
        });
        return ticket;
    }

    public void joined(UUID who) {
        gone.remove(Objects.requireNonNull(who, "who"));
    }

    public boolean stillHere(UUID who, Object ticket) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ticket, "ticket");
        AtomicBoolean held = new AtomicBoolean();
        beginning.computeIfPresent(who, (id, tickets) -> {
            held.set(tickets.remove(ticket));
            return tickets.isEmpty() ? null : tickets;
        });
        return held.get();
    }

    public void forget(UUID who, WarmupHandle handle) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(handle, "handle");
        pending.computeIfPresent(who, (id, entry) -> entry.handle() == handle ? null : entry);
    }

    public void clear() {
        pending.clear();
        beginning.clear();
        gone.clear();
    }

    private void reconcile(UUID who, Function<Entry, PendingTeleport.Outcome> step) {
        AtomicReference<@Nullable Stopped> stopped = new AtomicReference<>();
        pending.computeIfPresent(who, (id, entry) -> {
            PendingTeleport.Outcome outcome = step.apply(entry);
            WarmupCancelReason reason = outcome.cancelReason();
            if (reason != null) {
                stopped.set(new Stopped(entry.handle(), reason));
                return null;
            }
            return new Entry(outcome.state(), entry.handle(), entry.completesAt());
        });
        Stopped due = stopped.get();
        if (due != null) {
            stop(due.handle(), due.reason());
        }
    }

    private static void stop(WarmupHandle handle, WarmupCancelReason reason) {
        switch (reason) {
            case MOVED -> handle.cancel(CancelCause.MOVED);
            case ROTATED -> handle.cancel(CancelCause.ROTATED);
            case DAMAGED -> handle.cancel(CancelCause.DAMAGED);
            case INTERACTED -> handle.cancel(CancelCause.INTERACTED);
            case QUIT -> handle.cancel(CancelCause.QUIT);
            case ABORTED -> handle.cancel(CancelCause.ABORTED);
            case SUPERSEDED -> handle.supersede();
        }
    }

    private record Entry(PendingTeleport warmup, WarmupHandle handle, Instant completesAt) {}

    private record Stopped(WarmupHandle handle, WarmupCancelReason reason) {}
}
