package com.uxplima.uxmessentials.ranks.domain;

public record Prestige(int level) {

    public static final Prestige INITIAL = new Prestige(0);

    public Prestige {
        if (level < 0) {
            throw new IllegalArgumentException("prestige level must not be negative: " + level);
        }
    }

    public Prestige increment() {
        return new Prestige(level + 1);
    }

    public boolean isInitial() {
        return level == 0;
    }

    public boolean belowCap(int maxLevel) {
        return maxLevel <= 0 || level < maxLevel;
    }

    public double rewardMultiplier(double multiplier) {
        return 1.0 + level * (multiplier - 1.0);
    }
}
