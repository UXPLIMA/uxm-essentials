package com.uxplima.uxmessentials.npc.domain;

import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;

public record NpcName(String value) {

    public static final int MAX_LENGTH = 64;

    public NpcName {
        Objects.requireNonNull(value, "value");
    }

    public static NpcName of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String normalised = raw.strip().toLowerCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new InvalidNameException("npc name must not be blank", MAX_LENGTH);
        }
        if (normalised.length() > MAX_LENGTH) {
            throw new InvalidNameException("npc name must be at most " + MAX_LENGTH + " characters", MAX_LENGTH);
        }
        return new NpcName(normalised);
    }

    @Override
    public String toString() {
        return value;
    }
}
