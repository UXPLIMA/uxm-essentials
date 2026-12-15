package com.uxplima.uxmessentials.moderation.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record StaffPunishmentCount(Optional<UUID> staff, String staffName, int bans, int mutes, int warns, int kicks) {

    public StaffPunishmentCount {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(staffName, "staffName");
        if (staffName.isBlank()) {
            throw new IllegalArgumentException("staffName must not be blank");
        }
        requireNonNegative(bans, "bans");
        requireNonNegative(mutes, "mutes");
        requireNonNegative(warns, "warns");
        requireNonNegative(kicks, "kicks");
    }

    public int total() {
        return bans + mutes + warns + kicks;
    }

    private static void requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
    }
}
