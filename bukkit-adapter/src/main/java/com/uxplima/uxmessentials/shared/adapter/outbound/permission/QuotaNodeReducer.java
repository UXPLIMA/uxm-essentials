package com.uxplima.uxmessentials.shared.adapter.outbound.permission;

import java.util.Objects;
import java.util.OptionalLong;

import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaReduction;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class QuotaNodeReducer {

    private static final long UNLIMITED = -1L;

    private final QuotaFamily family;
    private final String unscopedPrefix;
    private final @Nullable String worldPrefix;

    private boolean unlimited;
    private boolean sawValue;
    private long running;

    private long stackDefault;

    QuotaNodeReducer(QuotaFamily family, @Nullable String worldName) {
        this.family = Objects.requireNonNull(family, "family");
        this.unscopedPrefix = family.node() + ".";
        this.worldPrefix =
                worldName == null ? null : family.node() + "." + worldName.toLowerCase(java.util.Locale.ROOT) + ".";
    }

    void seedDefault(long configDefault) {
        if (family.direction() == QuotaReduction.STACK) {
            stackDefault = configDefault;
        } else {
            accept(configDefault);
        }
    }

    void offerNode(String node) {
        Objects.requireNonNull(node, "node");
        OptionalLong value = valueOf(node);
        if (value.isPresent()) {
            accept(value.getAsLong());
        }
    }

    void offerMeta(long value) {
        accept(value);
    }

    QuotaResult result() {
        if (unlimited) {
            return QuotaResult.unlimited();
        }
        if (family.direction() == QuotaReduction.STACK) {
            return QuotaResult.limited(sawValue ? running : stackDefault);
        }
        return QuotaResult.limited(sawValue ? running : 0L);
    }

    private OptionalLong valueOf(String node) {
        String tail = matchTail(node);
        if (tail == null || tail.isEmpty() || tail.indexOf('.') >= 0) {
            return OptionalLong.empty();
        }
        try {
            return OptionalLong.of(Long.parseLong(tail));
        } catch (NumberFormatException notNumeric) {
            return OptionalLong.empty();
        }
    }

    private @Nullable String matchTail(String node) {
        if (worldPrefix != null && node.startsWith(worldPrefix)) {
            return node.substring(worldPrefix.length());
        }
        if (node.startsWith(unscopedPrefix)) {
            return node.substring(unscopedPrefix.length());
        }
        return null;
    }

    private void accept(long value) {
        if (family.direction() == QuotaReduction.MAX && value == UNLIMITED) {
            unlimited = true;
            return;
        }
        if (family.direction() == QuotaReduction.STACK) {
            if (value == UNLIMITED) {
                unlimited = true;
                return;
            }
            if (!sawValue) {
                running = 0L;
                sawValue = true;
            }
            running += value;
            return;
        }
        if (!sawValue) {
            running = value;
            sawValue = true;
            return;
        }
        running = family.direction() == QuotaReduction.MAX ? Math.max(running, value) : Math.min(running, value);
    }
}
