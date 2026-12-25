package com.uxplima.uxmessentials.shared.application.health;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public record HealthResult(HealthStatus status, List<MessageLine> lines) {

    public HealthResult {
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }

    public static HealthResult ok(MessageKey key, Object... values) {
        return new HealthResult(HealthStatus.OK, List.of(MessageLine.of(key, values)));
    }

    public static HealthResult warn(MessageKey key, Object... values) {
        return new HealthResult(HealthStatus.WARN, List.of(MessageLine.of(key, values)));
    }

    public static HealthResult fail(MessageKey key, Object... values) {
        return new HealthResult(HealthStatus.FAIL, List.of(MessageLine.of(key, values)));
    }
}
