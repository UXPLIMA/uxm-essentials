package com.uxplima.uxmessentials.vaults.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultItemHandBack;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jspecify.annotations.Nullable;

public final class VaultWindows<W> {

    private static final Duration REMEMBER_LANDED = Duration.ofMinutes(1);

    private static final int WRITE_LOCKS = 64;

    private static final int RETRIES = 5;

    private static final Duration FIRST_RETRY = Duration.ofMillis(500);

    private final SaveVault saveVault;
    private final VaultRepository repository;
    private final VaultItemHandBack handBack;
    private final Scheduler scheduler;
    private final BooleanSupplier running;
    private final Clock clock;
    private final Logger log;
    private final Map<VaultId, Window<W>> open = new HashMap<>();
    private final Map<VaultId, Closed<W>> closed = new HashMap<>();
    private final Map<VaultId, VaultStamp> landedHere = new HashMap<>();

    private final Object[] writeLocks = new Object[WRITE_LOCKS];
    private int writesUnderWay;

    public VaultWindows(
            SaveVault saveVault,
            VaultRepository repository,
            VaultItemHandBack handBack,
            Scheduler scheduler,
            BooleanSupplier running,
            Clock clock,
            Logger log) {
        this.saveVault = Objects.requireNonNull(saveVault, "saveVault");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.handBack = Objects.requireNonNull(handBack, "handBack");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.running = Objects.requireNonNull(running, "running");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
        for (int lock = 0; lock < WRITE_LOCKS; lock++) {
            writeLocks[lock] = new Object();
        }
    }

    public synchronized Optional<VaultContents> claim(PlayerRef viewer, PlayerRef owner, Vault vault, W window) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(window, "window");
        VaultId id = vault.id();
        if (open.containsKey(id)) {
            return Optional.empty();
        }
        open.put(id, new Window<>(viewer, owner, vault, window));
        return Optional.of(seedFrom(vault));
    }

    public synchronized Optional<Window<W>> holder(VaultId id) {
        return Optional.ofNullable(open.get(Objects.requireNonNull(id, "id")));
    }

    public Optional<Runnable> release(VaultId id, W window, VaultContents contents) {
        return snapshot(id, window, contents, true);
    }

    public Optional<Runnable> checkpoint(VaultId id, W window, VaultContents contents) {
        return snapshot(id, window, contents, false);
    }

    public List<Runnable> releaseLeft(
            UUID viewer, Predicate<W> seen, Function<W, VaultContents> contents, Consumer<W> released) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(seen, "seen");
        Objects.requireNonNull(contents, "contents");
        Objects.requireNonNull(released, "released");
        List<Runnable> writes = new ArrayList<>();
        for (Window<W> held : held()) {
            W window = held.window();
            VaultId id = held.vault().id();
            if (held.viewer().uuid().equals(viewer) && !seen.test(window) && holds(id, window)) {
                Optional<Runnable> write = release(id, window, contents.apply(window));
                if (write.isPresent()) {
                    released.accept(window);
                    writes.add(write.get());
                }
            }
        }
        return writes;
    }

    public synchronized boolean holds(VaultId id, W window) {
        Window<W> current = open.get(Objects.requireNonNull(id, "id"));
        return current != null && current.window() == window;
    }

    public synchronized List<Window<W>> held() {
        return List.copyOf(open.values());
    }

    public synchronized int count() {
        return open.size();
    }

    public synchronized void forget(VaultId id) {
        Closed<W> last = closed.get(Objects.requireNonNull(id, "id"));
        if (last != null && (last.state == State.LANDED || last.state == State.GONE)) {
            closed.remove(id);
            landedHere.remove(id);
        }
    }

    public synchronized List<String> unsettled() {
        List<String> names = new ArrayList<>();
        open.keySet().forEach(id -> names.add(id.owner() + "#" + id.index() + " (open)"));
        closed.forEach((id, last) -> {
            if (last.state == State.PENDING) {
                names.add(id.owner() + "#" + id.index() + " (not written)");
            }
        });
        return names;
    }

    public void logUnwritten() {
        List<Closed<W>> unwritten = new ArrayList<>();
        synchronized (this) {
            closed.values().stream().filter(last -> last.state == State.PENDING).forEach(unwritten::add);
        }
        unwritten.forEach(last -> logForOperator(last, "the module stopped before they were written"));
    }

    public synchronized boolean awaitIdle(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout");
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!open.isEmpty() || writesUnderWay > 0) {
            long left = deadline - System.nanoTime();
            if (left <= 0) {
                return false;
            }
            try {
                wait(Math.max(1L, left / 1_000_000L));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }

    private Optional<Runnable> snapshot(VaultId id, W window, VaultContents contents, boolean closing) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(window, "window");
        Objects.requireNonNull(contents, "contents");
        Closed<W> written;
        synchronized (this) {
            Window<W> current = open.get(id);
            if (current == null || current.window() != window) {
                return Optional.empty();
            }
            if (closing) {
                open.remove(id);
                notifyAll();
            }
            written = new Closed<>(current, contents, clock.instant(), closing ? State.PENDING : State.ADOPTED);
            closed.put(id, written);
            writesUnderWay++;
            forgetSettled();
        }
        return Optional.of(() -> write(id, written));
    }

    private VaultContents seedFrom(Vault vault) {
        Closed<W> last = closed.get(vault.id());
        if (last == null) {
            return vault.contents();
        }
        switch (last.state) {
            case PENDING, ADOPTED -> {
                last.state = State.ADOPTED;
                return last.contents;
            }
            case LANDED -> {
                VaultStamp landed = Objects.requireNonNull(last.landed, "landed");
                if (vault.stamp().before(landed)) {
                    return last.contents;
                }
                closed.remove(vault.id());
                landedHere.remove(vault.id());
                return vault.contents();
            }
            case GONE -> {
                if (vault.stamp().sameRow(last.window.vault().stamp())) {
                    return VaultContents.empty();
                }
                closed.remove(vault.id());
                landedHere.remove(vault.id());
                return vault.contents();
            }
        }
        throw new IllegalStateException("unknown state " + last.state);
    }

    private void write(VaultId id, Closed<W> written) {
        boolean finished = true;
        try {
            synchronized (writeLocks[Math.floorMod(id.hashCode(), WRITE_LOCKS)]) {
                VaultStamp base;
                synchronized (this) {
                    if (closed.get(id) != written) {
                        return;
                    }
                    VaultStamp fixed = written.base;
                    if (fixed == null) {
                        fixed = latest(written.window.vault().stamp(), landedHere.get(id));
                        written.base = fixed;
                    }
                    base = fixed;
                }
                Outcome outcome;
                RuntimeException failure = null;
                try {
                    outcome = attempt(id, written, base);
                } catch (RuntimeException thrown) {
                    failure = thrown;
                    outcome = learn(id, written, base);
                }
                switch (outcome.kind()) {
                    case RETRY -> finished = !retryLater(id, written, failure);
                    case CONFLICT -> conflict(id, written);
                    case LANDED, GONE -> {
                        if (failure != null) {
                            log.warn(
                                    "event=vault_write_failed owner={} index={} (the store shows {})",
                                    id.owner(),
                                    id.index(),
                                    outcome.kind() == Kind.LANDED ? "it landed" : "the vault is gone");
                        }
                        settle(id, written, Optional.ofNullable(outcome.landed()));
                    }
                }
            }
        } finally {
            if (finished) {
                synchronized (this) {
                    writesUnderWay--;
                    notifyAll();
                }
            }
        }
    }

    private void settle(VaultId id, Closed<W> written, Optional<VaultStamp> landed) {
        boolean giveBack = false;
        synchronized (this) {
            written.settledAt = clock.instant();
            if (landed.isPresent()) {
                written.landed = landed.get();
                landedHere.put(id, landed.get());
                if (written.state == State.PENDING) {
                    written.state = State.LANDED;
                }
            } else if (written.state == State.PENDING) {
                written.state = State.GONE;
                giveBack = true;
            }
        }
        if (giveBack && !written.contents.isEmpty()) {
            handBack.handBack(written.window.owner(), written.contents);
        }
    }

    private Outcome attempt(VaultId id, Closed<W> written, VaultStamp base) {
        Window<W> window = written.window;
        if (!window.staffView() || !written.rowMissing) {
            Optional<VaultStamp> stored =
                    saveVault.save(window.owner(), window.vault(), written.contents, written.at, written.writer, base);
            if (stored.isPresent()) {
                return Outcome.landed(stored.get());
            }
            Outcome learned = learn(id, written, base);
            if (!window.staffView() || !written.rowMissing || learned.kind() != Kind.RETRY) {
                return learned;
            }
        }
        return Outcome.landed(
                saveVault.keep(window.owner(), window.vault(), written.contents, written.at, written.writer));
    }

    private Outcome learn(VaultId id, Closed<W> written, VaultStamp base) {
        Optional<VaultRepository.LastWrite> row;
        try {
            row = repository.lastWrite(id);
        } catch (RuntimeException unreadable) {
            return Outcome.RETRY;
        }
        boolean staff = written.window.staffView();
        written.rowMissing = row.isEmpty();
        if (row.isEmpty()) {
            return staff ? Outcome.RETRY : Outcome.GONE;
        }
        VaultStamp now = row.get().stamp();
        if (written.writer.equals(row.get().writer())) {
            return Outcome.landed(now);
        }
        if (!now.sameRow(base)) {
            return staff ? Outcome.CONFLICT : Outcome.GONE;
        }
        return now.version() == base.version() ? Outcome.RETRY : Outcome.CONFLICT;
    }

    private void conflict(VaultId id, Closed<W> written) {
        log.warn(
                "event=vault_write_conflict owner={} index={} (two servers edited this vault: another server wrote it"
                        + " after the copy this server's window was built on, so this server's items were not written"
                        + " over it)",
                id.owner(),
                id.index());
        logForOperator(written, "two servers edited the vault; compare them with what it holds now");
    }

    private boolean retryLater(VaultId id, Closed<W> written, @Nullable RuntimeException failure) {
        if (running.getAsBoolean() && written.retries < RETRIES) {
            Duration delay = FIRST_RETRY.multipliedBy(1L << written.retries);
            written.retries++;
            log.warn(
                    "event=vault_write_retry owner={} index={} attempt={} in={} cause={}",
                    id.owner(),
                    id.index(),
                    written.retries,
                    delay,
                    failure == null
                            ? "the retry wrote nothing and the store could not tell why"
                            : String.valueOf(failure.getMessage()));
            scheduler.asyncAfter(delay, () -> write(id, written));
            return true;
        }
        String gaveUp = "event=vault_write_gave_up owner=" + id.owner() + " index=" + id.index() + " after "
                + written.retries + " retries";
        if (failure == null) {
            log.warn(gaveUp);
        } else {
            log.error(gaveUp, failure);
        }
        logForOperator(written, "every write of them failed");
        return false;
    }

    private void logForOperator(Closed<W> written, String why) {
        VaultId id = written.window.vault().id();
        log.warn(
                "event=vault_items_unwritten owner={} index={} items={} ({}; they stay in memory and a reopen"
                        + " takes them over, but they are lost if the server stops: give them back by hand)",
                id.owner(),
                id.index(),
                written.contents
                        .payload()
                        .map(Base64.getEncoder()::encodeToString)
                        .orElse(""),
                why);
    }

    private static VaultStamp latest(VaultStamp read, @Nullable VaultStamp landed) {
        if (landed != null && read.before(landed)) {
            return landed;
        }
        return read;
    }

    private void forgetSettled() {
        Instant cutoff = clock.instant().minus(REMEMBER_LANDED);
        List<VaultId> settled = new ArrayList<>();
        closed.forEach((id, last) -> {
            Instant at = last.settledAt;
            if ((last.state == State.LANDED || last.state == State.GONE) && at != null && at.isBefore(cutoff)) {
                settled.add(id);
            }
        });
        settled.forEach(closed::remove);
        landedHere.keySet().retainAll(closed.keySet());
    }

    private enum State {
        PENDING,
        ADOPTED,
        LANDED,
        GONE
    }

    private enum Kind {
        LANDED,
        GONE,
        RETRY,
        CONFLICT
    }

    private record Outcome(Kind kind, @Nullable VaultStamp landed) {

        static final Outcome GONE = new Outcome(Kind.GONE, null);
        static final Outcome RETRY = new Outcome(Kind.RETRY, null);
        static final Outcome CONFLICT = new Outcome(Kind.CONFLICT, null);

        static Outcome landed(VaultStamp stamp) {
            return new Outcome(Kind.LANDED, stamp);
        }
    }

    private static final class Closed<W> {
        private final Window<W> window;
        private final VaultContents contents;
        private final Instant at;
        private final String writer = UUID.randomUUID().toString();

        private State state;
        private @Nullable VaultStamp landed;
        private @Nullable Instant settledAt;
        private @Nullable VaultStamp base;
        private boolean rowMissing;

        private int retries;

        Closed(Window<W> window, VaultContents contents, Instant at, State state) {
            this.window = window;
            this.contents = contents;
            this.at = at;
            this.state = state;
        }
    }

    public record Window<W>(PlayerRef viewer, PlayerRef owner, Vault vault, W window) {

        public Window {
            Objects.requireNonNull(viewer, "viewer");
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(vault, "vault");
            Objects.requireNonNull(window, "window");
        }

        public boolean staffView() {
            return !viewer.uuid().equals(owner.uuid());
        }
    }
}
