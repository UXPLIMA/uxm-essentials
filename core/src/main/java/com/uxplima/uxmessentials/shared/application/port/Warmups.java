package com.uxplima.uxmessentials.shared.application.port;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface Warmups {

    WarmupHandle begin(PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel);

    default WarmupHandle begin(
            PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel, Runnable onSuperseded) {
        return begin(who, kind, onComplete, onCancel);
    }

    default WarmupHandle begin(
            PlayerRef who,
            WarmupKind kind,
            Runnable onComplete,
            Consumer<CancelCause> onCancel,
            Runnable onSuperseded) {
        Objects.requireNonNull(onCancel, "onCancel");
        return begin(who, kind, onComplete, () -> onCancel.accept(CancelCause.ABORTED), onSuperseded);
    }

    enum CancelCause {
        MOVED,

        ROTATED,

        DAMAGED,

        INTERACTED,

        QUIT,

        ABORTED
    }

    record WarmupKind(String feature, long defaultSeconds) {

        public WarmupKind {
            if (feature == null || feature.isBlank()) {
                throw new IllegalArgumentException("feature must be non-blank");
            }
            if (defaultSeconds < 0) {
                throw new IllegalArgumentException("defaultSeconds must be >= 0: " + defaultSeconds);
            }
        }

        public String warmupNode() {
            return SharedPermissions.featureWarmup(feature);
        }

        public String bypassNode() {
            return SharedPermissions.featureWarmupBypass(feature);
        }

        public Duration defaultDuration() {
            return Duration.ofSeconds(defaultSeconds);
        }
    }

    interface WarmupHandle {

        void cancel();

        default void cancel(CancelCause cause) {
            Objects.requireNonNull(cause, "cause");
            cancel();
        }

        default void supersede() {
            cancel();
        }

        boolean isComplete();

        boolean isCancelled();
    }

    final class RefusedWarmup implements WarmupHandle {

        @Override
        public void cancel() {}

        @Override
        public boolean isComplete() {
            return false;
        }

        @Override
        public boolean isCancelled() {
            return true;
        }
    }

    final class CompletedWarmup implements WarmupHandle {

        private final PlayerRef who;

        public CompletedWarmup(PlayerRef who) {
            this.who = Objects.requireNonNull(who, "who");
        }

        public PlayerRef player() {
            return who;
        }

        @Override
        public void cancel() {}

        @Override
        public boolean isComplete() {
            return true;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }
    }
}
