package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class InputActions {

    private InputActions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        bindings.action("input", unsupportedHere("input", log));
        bindings.action("confirm", unsupportedHere("confirm", log));
    }

    private static Consumer<MenuActionContext> unsupportedHere(String id, Logger log) {
        return ctx -> log.warn(
                "menu action '{}' is only valid as a top-level click step, not inside an else/deny/requirement chain; ignored",
                id);
    }
}
