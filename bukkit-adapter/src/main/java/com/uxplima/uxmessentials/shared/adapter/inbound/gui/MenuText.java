package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuText {

    private MenuText() {}

    public static void text(MenuBindings bindings, String name, Function<MenuContext, String> value) {
        Objects.requireNonNull(value, "value");
        bindings.placeholder(name, ctx -> StyledText.escape(value.apply(ctx)));
    }

    public static void markup(MenuBindings bindings, String name, Function<MenuContext, String> value) {
        bindings.placeholder(name, Objects.requireNonNull(value, "value"));
    }

    public static void textFallback(
            MenuBindings bindings, String prefix, BiFunction<String, MenuContext, String> value) {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(value, "value");
        bindings.placeholders()
                .fallback(id -> id.startsWith(prefix), (id, ctx) -> StyledText.escape(value.apply(id, ctx)));
    }

    public static void markupFallback(
            MenuBindings bindings, String prefix, BiFunction<String, MenuContext, String> value) {
        Objects.requireNonNull(prefix, "prefix");
        bindings.placeholders().fallback(id -> id.startsWith(prefix), Objects.requireNonNull(value, "value"));
    }
}
