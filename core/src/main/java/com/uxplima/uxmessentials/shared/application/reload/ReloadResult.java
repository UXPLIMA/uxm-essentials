package com.uxplima.uxmessentials.shared.application.reload;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public record ReloadResult(ReloadStatus status, MessageLine line) {

    public ReloadResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(line, "line");
    }

    public static ReloadResult applied(MessageKey key, Object... values) {
        return new ReloadResult(ReloadStatus.APPLIED, MessageLine.of(key, values));
    }

    public static ReloadResult restartRequired(MessageKey key, Object... values) {
        return new ReloadResult(ReloadStatus.RESTART_REQUIRED, MessageLine.of(key, values));
    }

    public static ReloadResult failed(MessageKey key, Object... values) {
        return new ReloadResult(ReloadStatus.FAILED, MessageLine.of(key, values));
    }
}
