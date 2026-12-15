package com.uxplima.uxmessentials.servertweaks.domain;

public final class ChatReportPolicy {

    private final boolean enabled;

    public ChatReportPolicy(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean shouldDeliverUnsigned(boolean alreadyUnsigned) {
        return enabled && !alreadyUnsigned;
    }
}
