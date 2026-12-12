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

/**
 * The list slice of the condition vocabulary: {@code list-empty:<source>} holds when the named list source has nothing
 * for this viewer, so a window draws its empty tile (a barrier saying the list is empty) over a blank page instead of
 * leaving the player to wonder whether it is still loading.
 *
 * <p>The source is the same id a list item's {@code source} names, written after the head:
 * {@code view = ["list-empty:homes:invited-players"]}. The runtime's registry-aware split finds the registered head
 * {@code list-empty} and carries the rest as {@code value}. A plain source is asked for its whole list; a paged one for
 * its first row. The source is asked with the window's own context, so its subject and arguments are the ones the list
 * itself is drawn with.
 *
 * <p>The condition fails closed: an unknown source, or one that throws, answers {@code false}, so the empty tile stays
 * hidden rather than covering a list that may have rows.
 */
public final class ListConditions {

    private static final PageRequest FIRST_ROW = new PageRequest(0, 1, "", Map.of());

    private ListConditions() {}

    /** Register {@code list-empty} into {@code bindings}; {@code log} is told when a source throws. */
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
