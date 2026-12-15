package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.PunishmentReport;
import com.uxplima.uxmessentials.moderation.domain.StaffPunishmentCount;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReviewPunishmentStats {

    private final SanctionHistory history;
    private final PunishmentStats stats;
    private final Notifier notifier;
    private final Clock clock;

    public ReviewPunishmentStats(SanctionHistory history, PunishmentStats stats, Notifier notifier, Clock clock) {
        this.history = Objects.requireNonNull(history, "history");
        this.stats = Objects.requireNonNull(stats, "stats");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void showServerWide(PlayerRef viewer, OptionalInt days) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(days, "days");
        renderServerWide(viewer, stats.aggregate(history.countsSince(since(days), Optional.empty())), days);
    }

    public void showForStaff(PlayerRef viewer, PlayerRef staff, OptionalInt days) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(days, "days");
        renderForStaff(
                viewer, staff, stats.aggregate(history.countsSince(since(days), Optional.of(staff.uuid()))), days);
    }

    private Instant since(OptionalInt days) {
        return days.isPresent() ? clock.instant().minus(Duration.ofDays(days.getAsInt())) : Instant.EPOCH;
    }

    private void renderServerWide(PlayerRef viewer, PunishmentReport report, OptionalInt days) {
        if (report.isEmpty()) {
            notifier.send(viewer, ModerationMessageKey.MOD_STATS_EMPTY);
            return;
        }
        ModerationMessageKey header =
                days.isPresent() ? ModerationMessageKey.MOD_STATS_HEADER_WINDOW : ModerationMessageKey.MOD_STATS_HEADER;
        notifier.send(viewer, header, headerPlaceholders(report, days));
        int rank = 1;
        for (StaffPunishmentCount row : report.leaderboard()) {
            notifier.send(viewer, ModerationMessageKey.MOD_STATS_ENTRY, entryPlaceholders(rank++, row));
        }
    }

    private void renderForStaff(PlayerRef viewer, PlayerRef staff, PunishmentReport report, OptionalInt days) {
        if (report.isEmpty()) {
            notifier.send(viewer, ModerationMessageKey.MOD_STATS_STAFF_EMPTY, Map.of("staff", staff.name()));
            return;
        }
        ModerationMessageKey key =
                days.isPresent() ? ModerationMessageKey.MOD_STATS_STAFF_WINDOW : ModerationMessageKey.MOD_STATS_STAFF;
        notifier.send(viewer, key, staffPlaceholders(staff, report.leaderboard().get(0), days));
    }

    private static Map<String, String> headerPlaceholders(PunishmentReport report, OptionalInt days) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("total", Integer.toString(report.total()));
        placeholders.put("bans", Integer.toString(report.totalBans()));
        placeholders.put("mutes", Integer.toString(report.totalMutes()));
        placeholders.put("warns", Integer.toString(report.totalWarns()));
        placeholders.put("kicks", Integer.toString(report.totalKicks()));
        placeholders.put("staffcount", Integer.toString(report.leaderboard().size()));
        days.ifPresent(value -> placeholders.put("days", Integer.toString(value)));
        return placeholders;
    }

    private static Map<String, String> entryPlaceholders(int rank, StaffPunishmentCount row) {
        return Map.of(
                "rank", Integer.toString(rank),
                "staff", row.staffName(),
                "bans", Integer.toString(row.bans()),
                "mutes", Integer.toString(row.mutes()),
                "warns", Integer.toString(row.warns()),
                "kicks", Integer.toString(row.kicks()),
                "total", Integer.toString(row.total()));
    }

    private static Map<String, String> staffPlaceholders(PlayerRef staff, StaffPunishmentCount row, OptionalInt days) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("staff", staff.name());
        placeholders.put("bans", Integer.toString(row.bans()));
        placeholders.put("mutes", Integer.toString(row.mutes()));
        placeholders.put("warns", Integer.toString(row.warns()));
        placeholders.put("kicks", Integer.toString(row.kicks()));
        placeholders.put("total", Integer.toString(row.total()));
        days.ifPresent(value -> placeholders.put("days", Integer.toString(value)));
        return placeholders;
    }
}
