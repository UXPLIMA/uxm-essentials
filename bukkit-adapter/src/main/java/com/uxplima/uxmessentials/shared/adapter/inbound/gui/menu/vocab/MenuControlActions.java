package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class MenuControlActions {

    private MenuControlActions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        bindings.action("refresh", safe("refresh", log, ctx -> ctx.control().refresh()));
        bindings.action("refresh-slot", safe("refresh-slot", log, MenuControlActions::refreshSlot));
        Consumer<MenuActionContext> reset =
                safe("reset-pagination", log, ctx -> ctx.control().resetPagination());
        bindings.action("reset-pagination", reset);
        bindings.action("reset-page", reset);
    }

    private static void refreshSlot(MenuActionContext ctx) {
        parseSlot(ctx.arg()).ifPresent(slot -> ctx.control().refreshSlot(slot));
    }

    public static OptionalInt parseSlot(String value) {
        Objects.requireNonNull(value, "value");
        try {
            return OptionalInt.of(Integer.parseInt(value.strip()));
        } catch (NumberFormatException notANumber) {
            return OptionalInt.empty();
        }
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_control_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }
}
