package com.uxplima.uxmessentials.kits.domain;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record KitSchedule(
        Set<DayOfWeek> days,
        Optional<LocalTime> dailyStart,
        Optional<LocalTime> dailyEnd,
        Optional<LocalDateTime> from,
        Optional<LocalDateTime> until) {

    private static final KitSchedule ALWAYS =
            new KitSchedule(Set.of(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public KitSchedule {
        Objects.requireNonNull(days, "days");
        Objects.requireNonNull(dailyStart, "dailyStart");
        Objects.requireNonNull(dailyEnd, "dailyEnd");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(until, "until");
        days = days.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(days));
    }

    public static KitSchedule always() {
        return ALWAYS;
    }

    public boolean isAlways() {
        return days.isEmpty() && dailyStart.isEmpty() && dailyEnd.isEmpty() && from.isEmpty() && until.isEmpty();
    }

    public boolean isAvailableAt(LocalDateTime now) {
        Objects.requireNonNull(now, "now");
        if (from.isPresent() && now.isBefore(from.get())) {
            return false;
        }
        if (until.isPresent() && !now.isBefore(until.get())) {
            return false;
        }
        if (!days.isEmpty() && !days.contains(now.getDayOfWeek())) {
            return false;
        }
        if (dailyStart.isPresent() || dailyEnd.isPresent()) {
            return inDailyWindow(now.toLocalTime());
        }
        return true;
    }

    private boolean inDailyWindow(LocalTime time) {
        LocalTime start = dailyStart.orElse(LocalTime.MIN);
        LocalTime end = dailyEnd.orElse(LocalTime.MAX);
        if (!start.isAfter(end)) {
            return !time.isBefore(start) && time.isBefore(end);
        }
        return !time.isBefore(start) || time.isBefore(end);
    }
}
