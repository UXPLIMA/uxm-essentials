package com.uxplima.uxmessentials.moderation.domain;

import java.util.List;
import java.util.Objects;
import java.util.function.ToIntFunction;

public record PunishmentReport(List<StaffPunishmentCount> leaderboard) {

    public PunishmentReport {
        leaderboard = List.copyOf(Objects.requireNonNull(leaderboard, "leaderboard"));
    }

    public boolean isEmpty() {
        return leaderboard.isEmpty();
    }

    public int totalBans() {
        return sum(StaffPunishmentCount::bans);
    }

    public int totalMutes() {
        return sum(StaffPunishmentCount::mutes);
    }

    public int totalWarns() {
        return sum(StaffPunishmentCount::warns);
    }

    public int totalKicks() {
        return sum(StaffPunishmentCount::kicks);
    }

    public int total() {
        return sum(StaffPunishmentCount::total);
    }

    private int sum(ToIntFunction<StaffPunishmentCount> field) {
        return leaderboard.stream().mapToInt(field).sum();
    }
}
