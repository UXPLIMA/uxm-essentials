package com.uxplima.uxmessentials.ranks.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum RankRequirementType {
    MONEY("money"),

    PLAYTIME("playtime"),

    PLAYTIME_ACTIVE("playtime-active"),

    PERMISSION("permission"),

    PREVIOUS_RANK("previous-rank"),

    PLACEHOLDER("placeholder"),

    ITEM("item");

    private final String keyword;

    RankRequirementType(String keyword) {
        this.keyword = keyword;
    }

    public String keyword() {
        return keyword;
    }

    public static Optional<RankRequirementType> parse(String keyword) {
        Objects.requireNonNull(keyword, "keyword");
        String normalized = keyword.strip().toLowerCase(Locale.ROOT);
        if (normalized.equals("prev-rank") || normalized.equals("prevrank")) {
            return Optional.of(PREVIOUS_RANK);
        }
        for (RankRequirementType type : values()) {
            if (type.keyword.equals(normalized)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
