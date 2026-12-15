package com.uxplima.uxmessentials.customcommands.application;

import java.time.Duration;
import java.util.Objects;

public sealed interface RunOutcome {

    String gate();

    record Ok() implements RunOutcome {
        @Override
        public String gate() {
            return "none";
        }
    }

    record ConsoleDenied() implements RunOutcome {
        @Override
        public String gate() {
            return "console";
        }
    }

    record NoPermission() implements RunOutcome {
        @Override
        public String gate() {
            return "permission";
        }
    }

    record ArgumentRefused(String argument, boolean text) implements RunOutcome {

        public ArgumentRefused {
            Objects.requireNonNull(argument, "argument");
        }

        @Override
        public String gate() {
            return "argument";
        }
    }

    record DepthExceeded() implements RunOutcome {
        @Override
        public String gate() {
            return "depth";
        }
    }

    record RequirementsFailed() implements RunOutcome {
        @Override
        public String gate() {
            return "requirements";
        }
    }

    record OnCooldown(Duration remaining) implements RunOutcome {

        public OnCooldown {
            Objects.requireNonNull(remaining, "remaining");
        }

        @Override
        public String gate() {
            return "cooldown";
        }
    }

    record WarmupStarted(Duration countdown) implements RunOutcome {

        public WarmupStarted {
            Objects.requireNonNull(countdown, "countdown");
        }

        @Override
        public String gate() {
            return "warmup";
        }
    }

    record WarmupCancelled() implements RunOutcome {
        @Override
        public String gate() {
            return "warmup";
        }
    }

    record WarmupReplaced() implements RunOutcome {
        @Override
        public String gate() {
            return "warmup";
        }
    }

    record FeeBackendMissing() implements RunOutcome {
        @Override
        public String gate() {
            return "currency";
        }
    }

    record CannotAfford(double cost) implements RunOutcome {
        @Override
        public String gate() {
            return "cost";
        }
    }
}
