package com.uxplima.uxmessentials.shared.domain.action;

import java.util.Objects;

public record ClickAction(ClickTrigger trigger, ClickActionType type, String value) {

    public ClickAction {
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(value, "value");
    }
}
