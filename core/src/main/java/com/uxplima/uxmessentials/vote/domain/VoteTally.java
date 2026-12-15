package com.uxplima.uxmessentials.vote.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.IsoFields;
import java.util.Objects;

public record VoteTally(
        long alltime,
        long daily,
        long weekly,
        long monthly,
        long dayKey,
        long weekKey,
        long monthKey,
        long currentStreak,
        long bestStreak,
        long streakDayKey) {

    public VoteTally {
        if (alltime < 0) throw new IllegalArgumentException("alltime must not be negative: " + alltime);
        if (daily < 0) throw new IllegalArgumentException("daily must not be negative: " + daily);
        if (weekly < 0) throw new IllegalArgumentException("weekly must not be negative: " + weekly);
        if (monthly < 0) throw new IllegalArgumentException("monthly must not be negative: " + monthly);
        if (dayKey < 0) throw new IllegalArgumentException("dayKey must not be negative: " + dayKey);
        if (weekKey < 0) throw new IllegalArgumentException("weekKey must not be negative: " + weekKey);
        if (monthKey < 0) throw new IllegalArgumentException("monthKey must not be negative: " + monthKey);
        if (currentStreak < 0)
            throw new IllegalArgumentException("currentStreak must not be negative: " + currentStreak);
        if (bestStreak < 0) throw new IllegalArgumentException("bestStreak must not be negative: " + bestStreak);
        if (streakDayKey < 0) throw new IllegalArgumentException("streakDayKey must not be negative: " + streakDayKey);
    }

    public static VoteTally empty() {
        return new VoteTally(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L);
    }

    public VoteTally recordVote(Instant now, ZoneId zone) {
        return recordVote(now, zone, 0);
    }

    public VoteTally recordVote(Instant now, ZoneId zone, int graceDays) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(zone, "zone");

        LocalDate date = LocalDate.ofInstant(now, zone);
        long currentDayKey = date.toEpochDay();
        long currentWeekKey = isoWeekKey(date);
        long currentMonthKey = monthKey(date);

        long newDaily = (currentDayKey == dayKey) ? daily + 1 : 1L;
        long newWeekly = (currentWeekKey == weekKey) ? weekly + 1 : 1L;
        long newMonthly = (currentMonthKey == monthKey) ? monthly + 1 : 1L;

        int grace = Math.max(0, graceDays);
        long newCurrentStreak = nextStreak(currentDayKey, grace);
        long newBestStreak = Math.max(bestStreak, newCurrentStreak);

        return new VoteTally(
                alltime + 1,
                newDaily,
                newWeekly,
                newMonthly,
                currentDayKey,
                currentWeekKey,
                currentMonthKey,
                newCurrentStreak,
                newBestStreak,
                currentDayKey);
    }

    private long nextStreak(long currentDayKey, int grace) {
        if (streakDayKey == 0) {
            return 1L;
        }
        long delta = currentDayKey - streakDayKey;
        if (delta == 0) {
            return currentStreak;
        }
        if (delta >= 1 && delta <= 1 + grace) {
            return currentStreak + 1;
        }
        return 1L;
    }

    public long countFor(VotePeriod period) {
        Objects.requireNonNull(period, "period");
        return switch (period) {
            case ALLTIME -> alltime;
            case DAILY -> daily;
            case WEEKLY -> weekly;
            case MONTHLY -> monthly;
        };
    }

    public long countIn(VotePeriod period, Instant now, ZoneId zone) {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(zone, "zone");
        LocalDate date = LocalDate.ofInstant(now, zone);
        return switch (period) {
            case ALLTIME -> alltime;
            case DAILY -> dayKey == date.toEpochDay() ? daily : 0L;
            case WEEKLY -> weekKey == isoWeekKey(date) ? weekly : 0L;
            case MONTHLY -> monthKey == monthKey(date) ? monthly : 0L;
        };
    }

    private static long isoWeekKey(LocalDate date) {
        int weekYear = date.get(IsoFields.WEEK_BASED_YEAR);
        int weekOfYear = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        return (long) weekYear * 100 + weekOfYear;
    }

    private static long monthKey(LocalDate date) {
        YearMonth ym = YearMonth.from(date);
        return (long) ym.getYear() * 12 + ym.getMonthValue();
    }
}
