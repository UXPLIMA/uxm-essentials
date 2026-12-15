package com.uxplima.uxmessentials.kits.domain;

import java.util.Objects;
import java.util.Optional;

public record KitAction(KitActionType type, String value, boolean beforeItems, boolean countAsItem) {

    public KitAction {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(value, "value");
    }

    public static KitAction of(KitActionType type, String value) {
        return new KitAction(type, value, false, false);
    }

    public static Optional<KitAction> parse(String type, String value, boolean beforeItems, boolean countAsItem) {
        Objects.requireNonNull(value, "value");
        return KitActionType.parse(type).map(t -> new KitAction(t, value, beforeItems, countAsItem));
    }
}
