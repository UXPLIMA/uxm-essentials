package com.uxplima.uxmessentials.shared.adapter.outbound.integration;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public enum IntegrationFamily {
    PERMISSIONS("permissions"),
    ECONOMY("economy"),
    PLACEHOLDERS("placeholders"),
    ITEMS("custom items"),
    CLAIMS("land claims"),
    REGIONS("regions"),
    MAPS("web maps"),
    VOTE("voting"),
    BEDROCK("bedrock"),
    LOGIN("login"),
    VANISH("vanish"),
    COMBAT("combat"),
    PROTOCOL("client protocol"),
    CONDITIONS("menu conditions");

    private final String label;

    IntegrationFamily(String label) {
        this.label = Objects.requireNonNull(label, "label");
    }

    public String label() {
        return label;
    }
}
