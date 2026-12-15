package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.PageRequest;
import com.uxplima.uxmlib.menu.eval.PagedResult;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class ListConditions {

    private static final PageRequest FIRST_ROW = new PageRequest(0, 1, "", Map.of());

    private ListConditions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        bindings.condition("list-empty", (ctx, args) -> {
            String source = args.getOrDefault("value", "").strip();
            try {
                return isEmpty(bindings, source, ctx);
            } catch (RuntimeException sourceFailed) {
                log.warn(
                        "event=menu_list_condition_failed condition=list-empty source={} error={}",
                        source,
                        sourceFailed.getClass().getSimpleName());
                return false;
            }
        });
    }

    private static boolean isEmpty(MenuBindings bindings, String source, MenuContext ctx) {
        if (source.isEmpty()) {
            return false;
        }
        Optional<Function<MenuContext, List<?>>> plain = bindings.list(source);
        if (plain.isPresent()) {
            return plain.get().apply(ctx).isEmpty();
        }
        Optional<BiFunction<MenuContext, PageRequest, PagedResult<?>>> paged = bindings.pagedList(source);
        if (paged.isPresent()) {
            PagedResult<?> first = paged.get().apply(ctx, FIRST_ROW);
            return first.rows().isEmpty() && first.pinned().isEmpty();
        }
        return false;
    }
}
