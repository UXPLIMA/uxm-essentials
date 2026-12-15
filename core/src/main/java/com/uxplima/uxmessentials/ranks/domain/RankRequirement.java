package com.uxplima.uxmessentials.ranks.domain;

import java.util.Objects;
import java.util.Optional;

public record RankRequirement(RankRequirementType type, String value) {

    public RankRequirement {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("rank requirement value must not be blank");
        }
    }

    public static Optional<RankRequirement> parse(String entry) {
        Objects.requireNonNull(entry, "entry");
        String text = entry.strip();
        int split = indexOfFirstSpace(text);
        if (split < 0) {
            return Optional.empty();
        }
        String keyword = text.substring(0, split);
        String value = text.substring(split + 1).strip();
        if (value.isEmpty()) {
            return Optional.empty();
        }
        return RankRequirementType.parse(keyword).map(type -> new RankRequirement(type, value));
    }

    private static int indexOfFirstSpace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}
