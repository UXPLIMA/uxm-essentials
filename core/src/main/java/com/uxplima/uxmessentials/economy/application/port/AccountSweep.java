package com.uxplima.uxmessentials.economy.application.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SweepKind;
import com.uxplima.uxmessentials.economy.domain.SweepMode;
import com.uxplima.uxmessentials.economy.domain.SweepScope;
import com.uxplima.uxmessentials.economy.domain.SweepState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public interface AccountSweep {

    Opening open(
            SweepKind kind,
            SweepScope scope,
            SweepMode mode,
            Money amount,
            EconomyReason reason,
            PlayerRef actor,
            long at);

    Step advance(Sweep sweep);

    void settle(Sweep sweep, SweepOutcome done);

    void pause(Sweep sweep, String error);

    List<Sweep> resumable();

    List<SweepStatus> unfinished();

    Optional<SweepStatus> cancel(String id, long at);

    sealed interface Opening permits Opened, Busy {}

    record Opened(Sweep sweep) implements Opening {

        public Opened {
            Objects.requireNonNull(sweep, "sweep");
        }
    }

    record Busy(SweepStatus existing) implements Opening {

        public Busy {
            Objects.requireNonNull(existing, "existing");
        }
    }

    record Sweep(
            String id,
            SweepKind kind,
            SweepScope scope,
            SweepMode mode,
            Money amount,
            EconomyReason reason,
            PlayerRef actor,
            long startedAt) {

        public Sweep {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(amount, "amount");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(actor, "actor");
        }
    }

    record SweepStatus(
            String id,
            SweepKind kind,
            SweepScope scope,
            SweepMode mode,
            String currency,
            BigDecimal amount,
            EconomyReason reason,
            PlayerRef actor,
            SweepState state,
            SweepOutcome total,
            long startedAt,
            @Nullable String lastError) {

        public SweepStatus {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(amount, "amount");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(actor, "actor");
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(total, "total");
        }
    }

    record Step(
            SweepOutcome total,
            List<UUID> changedOwners,
            List<PlayerRef> calls,
            Progress progress,
            @Nullable String error) {

        public Step {
            Objects.requireNonNull(total, "total");
            changedOwners = List.copyOf(changedOwners);
            calls = List.copyOf(calls);
            Objects.requireNonNull(progress, "progress");
        }

        public Step(SweepOutcome total, List<UUID> changedOwners, Progress progress) {
            this(total, changedOwners, List.of(), progress, null);
        }
    }

    enum Progress {
        MORE,
        FINISHED,
        ENDED,
        FAILED,
        BUSY
    }

    record SweepOutcome(int changed, int skipped, int gone, int uncertain) {

        public SweepOutcome {
            if (changed < 0 || skipped < 0 || gone < 0 || uncertain < 0) {
                throw new IllegalArgumentException(
                        "counts must not be negative: " + changed + ", " + skipped + ", " + gone + ", " + uncertain);
            }
        }

        public SweepOutcome(int changed, int skipped, int gone) {
            this(changed, skipped, gone, 0);
        }

        public static SweepOutcome none() {
            return new SweepOutcome(0, 0, 0, 0);
        }

        public SweepOutcome plus(SweepOutcome other) {
            Objects.requireNonNull(other, "other");
            return new SweepOutcome(
                    changed + other.changed, skipped + other.skipped, gone + other.gone, uncertain + other.uncertain);
        }
    }
}
