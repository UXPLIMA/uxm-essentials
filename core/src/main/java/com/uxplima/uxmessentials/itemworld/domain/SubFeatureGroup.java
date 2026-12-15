package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Objects;

public enum SubFeatureGroup {
    ITEM_UTILS("item-utils"),

    WORKSTATIONS("workstations"),

    CLEANUP("cleanup"),

    POWERTOOL("powertool"),

    MOB_ENTITY("mob-entity"),

    TIME_WEATHER("time-weather"),

    ADMIN_FUN("admin-fun");

    private final String configKey;

    SubFeatureGroup(String configKey) {
        this.configKey = configKey;
    }

    public String configKey() {
        return configKey;
    }

    public static SubFeatureGroup byConfigKey(String key) {
        Objects.requireNonNull(key, "key");
        for (SubFeatureGroup group : values()) {
            if (group.configKey.equals(key)) {
                return group;
            }
        }
        throw new IllegalArgumentException("unknown itemworld sub-feature group: " + key);
    }
}
