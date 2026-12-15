package com.uxplima.uxmessentials.teleport.domain;

public record YBand(int minY, int maxY) {

    public YBand {
        if (maxY < minY) {
            throw new IllegalArgumentException("maxY must be >= minY: [" + minY + ", " + maxY + "]");
        }
    }

    public static YBand unbounded() {
        return new YBand(Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public boolean contains(double y) {
        return y >= minY && y <= maxY;
    }
}
