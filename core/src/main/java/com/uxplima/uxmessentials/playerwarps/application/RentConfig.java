package com.uxplima.uxmessentials.playerwarps.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;

public record RentConfig(
        boolean enabled,
        BigDecimal amount,
        String currencyId,
        Duration period,
        Duration grace,
        Duration hardDeleteAfter,
        List<Duration> reminderWindows,
        Set<String> exemptPlayers,
        Set<String> exemptCategories,
        Set<String> exemptWorlds) {

    public RentConfig {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(grace, "grace");
        Objects.requireNonNull(hardDeleteAfter, "hardDeleteAfter");
        Objects.requireNonNull(reminderWindows, "reminderWindows");
        Objects.requireNonNull(exemptPlayers, "exemptPlayers");
        Objects.requireNonNull(exemptCategories, "exemptCategories");
        Objects.requireNonNull(exemptWorlds, "exemptWorlds");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("rent amount must not be negative: " + amount);
        }
        if (hardDeleteAfter.isNegative()) {
            throw new IllegalArgumentException("rent hard delete delay must not be negative: " + hardDeleteAfter);
        }
        reminderWindows = normalizeWindows(reminderWindows);
        exemptPlayers = lowerCased(exemptPlayers);
        exemptCategories = lowerCased(exemptCategories);
        exemptWorlds = lowerCased(exemptWorlds);
    }

    public static RentConfig disabled() {
        return new RentConfig(
                false,
                BigDecimal.ZERO,
                "default",
                Duration.ofDays(7),
                Duration.ofDays(3),
                Duration.ZERO,
                List.of(),
                Set.of(),
                Set.of(),
                Set.of());
    }

    public boolean hardDeletes() {
        return enabled && !hardDeleteAfter.isZero();
    }

    public int maxReminderStage() {
        return reminderWindows.size();
    }

    public Duration widestReminderWindow() {
        return reminderWindows.isEmpty() ? Duration.ZERO : reminderWindows.get(0);
    }

    public boolean isExempt(PlayerWarp warp) {
        Objects.requireNonNull(warp, "warp");
        if (exemptPlayers.contains(lower(warp.owner().uuid().toString()))
                || exemptPlayers.contains(lower(warp.ownerName()))) {
            return true;
        }
        if (warp.categoryId().map(id -> exemptCategories.contains(lower(id))).orElse(false)) {
            return true;
        }
        return exemptWorlds.contains(lower(warp.location().world().name()));
    }

    private static List<Duration> normalizeWindows(List<Duration> windows) {
        return windows.stream()
                .filter(w -> w != null && !w.isZero() && !w.isNegative())
                .distinct()
                .sorted((a, b) -> b.compareTo(a))
                .collect(Collectors.collectingAndThen(Collectors.toCollection(ArrayList::new), List::copyOf));
    }

    private static Set<String> lowerCased(Set<String> values) {
        return values.stream().map(RentConfig::lower).collect(Collectors.toUnmodifiableSet());
    }

    private static String lower(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}
