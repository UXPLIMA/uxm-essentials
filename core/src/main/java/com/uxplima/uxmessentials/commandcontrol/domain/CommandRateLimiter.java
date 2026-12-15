package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class CommandRateLimiter {

    private final boolean enabled;
    private final int maxPerWindow;
    private final long windowMillis;
    private final SpamAction action;

    private CommandRateLimiter(boolean enabled, int maxPerWindow, long windowMillis, SpamAction action) {
        this.enabled = enabled;
        this.maxPerWindow = maxPerWindow;
        this.windowMillis = windowMillis;
        this.action = action;
    }

    public static CommandRateLimiter of(boolean enabled, int maxPerWindow, int windowSeconds, SpamAction action) {
        Objects.requireNonNull(action, "action");
        if (maxPerWindow <= 0) {
            throw new IllegalArgumentException("maxPerWindow must be positive");
        }
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("windowSeconds must be positive");
        }
        return new CommandRateLimiter(enabled, maxPerWindow, windowSeconds * 1000L, action);
    }

    public Evaluation evaluate(@Nullable CommandWindow previous, long nowMillis) {
        CommandWindow base = previous == null ? CommandWindow.empty() : previous;
        CommandWindow updated = base.record(nowMillis, windowMillis);
        return new Evaluation(updated, updated.size() > maxPerWindow);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public SpamAction action() {
        return action;
    }

    public record Evaluation(CommandWindow window, boolean tripped) {

        public Evaluation {
            Objects.requireNonNull(window, "window");
        }
    }
}
