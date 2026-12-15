package com.uxplima.uxmessentials.moderation.application;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory.Tally;
import com.uxplima.uxmessentials.moderation.domain.PunishmentReport;
import com.uxplima.uxmessentials.moderation.domain.StaffPunishmentCount;

public final class PunishmentStats {

    public PunishmentReport aggregate(List<Tally> tallies) {
        Objects.requireNonNull(tallies, "tallies");
        Map<String, Accumulator> byStaff = new LinkedHashMap<>();
        for (Tally tally : tallies) {
            byStaff.computeIfAbsent(identity(tally), key -> new Accumulator(tally))
                    .add(tally);
        }
        return new PunishmentReport(byStaff.values().stream()
                .map(Accumulator::toCount)
                .filter(count -> count.total() > 0)
                .sorted(Comparator.comparingInt(StaffPunishmentCount::total)
                        .reversed()
                        .thenComparing(count -> count.staffName().toLowerCase(Locale.ROOT))
                        .thenComparing(StaffPunishmentCount::staffName))
                .toList());
    }

    private static String identity(Tally tally) {
        return tally.actor().map(UUID::toString).orElseGet(() -> "console:" + tally.actorName());
    }

    private static final class Accumulator {

        private final Optional<UUID> uuid;
        private String name;
        private Instant latest = Instant.MIN;
        private int bans;
        private int mutes;
        private int warns;
        private int kicks;

        Accumulator(Tally first) {
            this.uuid = first.actor();
            this.name = first.actorName();
        }

        void add(Tally tally) {
            if (tally.latest().isAfter(latest)) {
                name = tally.actorName();
                latest = tally.latest();
            }
            switch (tally.action()) {
                case BAN -> bans += tally.count();
                case MUTE -> mutes += tally.count();
                case WARN -> warns += tally.count();
                case KICK -> kicks += tally.count();
                case UNBAN, UNMUTE -> {}
            }
        }

        StaffPunishmentCount toCount() {
            return new StaffPunishmentCount(uuid, name, bans, mutes, warns, kicks);
        }
    }
}
