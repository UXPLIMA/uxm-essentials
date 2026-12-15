package com.uxplima.uxmessentials.vaults.domain;

public record VaultSize(int rows) {

    public static final int MIN_ROWS = 1;

    public static final int MAX_ROWS = 6;

    public static final int SLOTS_PER_ROW = 9;

    public VaultSize {
        if (rows < MIN_ROWS || rows > MAX_ROWS) {
            throw new IllegalArgumentException("vault rows must be in [" + MIN_ROWS + ", " + MAX_ROWS + "]: " + rows);
        }
    }

    public static VaultSize ofClamped(long rows) {
        long clamped = Math.max(MIN_ROWS, Math.min(MAX_ROWS, rows));
        return new VaultSize((int) clamped);
    }

    public int slots() {
        return rows * SLOTS_PER_ROW;
    }
}
