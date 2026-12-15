package com.uxplima.uxmessentials.shared.application.reload;

public enum ReloadStatus {
    APPLIED,

    RESTART_REQUIRED,

    FAILED;

    public ReloadStatus worst(ReloadStatus other) {
        return compareTo(other) >= 0 ? this : other;
    }
}
