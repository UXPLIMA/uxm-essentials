package com.uxplima.uxmessentials.shared.domain.claim;

public enum ClaimDecision {
    ALLOWED,

    DENIED_FOREIGN,

    DENIED_REQUIRED,

    DENIED_TOO_CLOSE,

    DENIED_ACCESS;

    public boolean allowed() {
        return this == ALLOWED;
    }
}
