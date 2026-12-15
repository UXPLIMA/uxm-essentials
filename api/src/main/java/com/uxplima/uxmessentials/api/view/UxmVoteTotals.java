package com.uxplima.uxmessentials.api.view;

public record UxmVoteTotals(long allTime, long daily, long weekly, long monthly, long currentStreak, long bestStreak) {

    public static UxmVoteTotals empty() {
        return new UxmVoteTotals(0L, 0L, 0L, 0L, 0L, 0L);
    }

    public boolean hasVoted() {
        return allTime > 0L;
    }
}
