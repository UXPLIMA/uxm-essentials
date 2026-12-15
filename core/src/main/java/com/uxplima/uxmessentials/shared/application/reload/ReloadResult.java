package com.uxplima.uxmessentials.shared.application.reload;

import java.util.Objects;

public record ReloadResult(ReloadStatus status, String message) {

    public ReloadResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(message, "message");
    }

    public static ReloadResult applied(String message) {
        return new ReloadResult(ReloadStatus.APPLIED, message);
    }

    public static ReloadResult restartRequired(String message) {
        return new ReloadResult(ReloadStatus.RESTART_REQUIRED, message);
    }

    public static ReloadResult failed(String message) {
        return new ReloadResult(ReloadStatus.FAILED, message);
    }
}
