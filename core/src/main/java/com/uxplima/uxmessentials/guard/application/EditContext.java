package com.uxplima.uxmessentials.guard.application;

import java.util.Objects;

public record EditContext(String actor, boolean mayEditLocked) {

    public EditContext {
        Objects.requireNonNull(actor, "actor");
    }

    public static final EditContext CONSOLE = new EditContext("console", true);
}
