package com.uxplima.uxmessentials.shared.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.Nullable;

public interface Permissions {

    boolean has(PlayerRef who, String node);

    default Optional<Boolean> read(PlayerRef who, String node) {
        return Optional.of(has(who, node));
    }

    QuotaResult resolveQuota(PlayerRef who, QuotaFamily family, @Nullable WorldRef world, long configDefault);

    enum QuotaReduction {
        MAX,
        MIN,
        STACK
    }

    record QuotaFamily(String node, QuotaReduction direction) {

        public QuotaFamily {
            if (node == null || node.isBlank()) {
                throw new IllegalArgumentException("node must be non-blank");
            }
            if (direction == null) {
                throw new IllegalArgumentException("direction must be set");
            }
        }

        public static QuotaFamily quota(String node) {
            return new QuotaFamily(node, QuotaReduction.MAX);
        }

        public static QuotaFamily threshold(String node) {
            return new QuotaFamily(node, QuotaReduction.MIN);
        }

        public static QuotaFamily stack(String node) {
            return new QuotaFamily(node, QuotaReduction.STACK);
        }
    }

    sealed interface QuotaResult permits QuotaResult.Limited, QuotaResult.Unlimited {

        static QuotaResult limited(long value) {
            return new Limited(value);
        }

        static QuotaResult unlimited() {
            return Unlimited.INSTANCE;
        }

        boolean isUnlimited();

        long orElse(long fallback);

        record Limited(long value) implements QuotaResult {
            @Override
            public boolean isUnlimited() {
                return false;
            }

            @Override
            public long orElse(long fallback) {
                return value;
            }
        }

        record Unlimited() implements QuotaResult {

            private static final Unlimited INSTANCE = new Unlimited();

            @Override
            public boolean isUnlimited() {
                return true;
            }

            @Override
            public long orElse(long fallback) {
                return fallback;
            }
        }

        default Optional<Long> asLong() {
            return this instanceof Limited limited ? Optional.of(limited.value()) : Optional.empty();
        }
    }
}
