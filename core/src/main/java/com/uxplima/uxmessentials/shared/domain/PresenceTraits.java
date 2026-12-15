package com.uxplima.uxmessentials.shared.domain;

public record PresenceTraits(int hiddenLevel, boolean staff) {

    public static final int VISIBLE = 0;

    public static final int UNKNOWN_LEVEL = 100_000;

    public static final PresenceTraits PLAIN = new PresenceTraits(VISIBLE, false);

    public static final PresenceTraits UNKNOWN = new PresenceTraits(UNKNOWN_LEVEL, false);

    public PresenceTraits {
        hiddenLevel = Math.max(VISIBLE, hiddenLevel);
    }

    public boolean visibleTo(int seeLevel) {
        return hiddenLevel == VISIBLE || seeLevel >= hiddenLevel;
    }
}
