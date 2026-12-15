package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.ListControlSyntax;

public final class ListControlActions {

    private ListControlActions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        bindings.action(ListControlSyntax.SORT_ACTION, safe(ListControlSyntax.SORT_ACTION, log, ctx -> sort(ctx, log)));
        bindings.action(
                ListControlSyntax.FILTER_ACTION, safe(ListControlSyntax.FILTER_ACTION, log, ctx -> filter(ctx, log)));
        bindings.action(
                ListControlSyntax.SEARCH_ACTION, safe(ListControlSyntax.SEARCH_ACTION, log, ctx -> search(ctx, log)));
    }

    private static void sort(MenuActionContext ctx, Logger log) {
        ListControlSyntax.parseSort(ctx.arg())
                .ifPresentOrElse(
                        ref -> ctx.control().sortList(ref.listId(), ref.direction()),
                        () -> warnUnparseable(ListControlSyntax.SORT_ACTION, ctx, log));
    }

    private static void filter(MenuActionContext ctx, Logger log) {
        ListControlSyntax.parseFilter(ctx.arg())
                .ifPresentOrElse(
                        ref -> ctx.control().filterList(ref.listId(), ref.key(), ref.value()),
                        () -> warnUnparseable(ListControlSyntax.FILTER_ACTION, ctx, log));
    }

    private static void search(MenuActionContext ctx, Logger log) {
        ListControlSyntax.parseSearch(ctx.arg())
                .ifPresentOrElse(
                        ref -> ctx.control().searchList(ref.listId(), ref.key(), ref.prompt()),
                        () -> warnUnparseable(ListControlSyntax.SEARCH_ACTION, ctx, log));
    }

    private static void warnUnparseable(String action, MenuActionContext ctx, Logger log) {
        log.warn("event=list_control_action_unparseable action={} value={}", action, ctx.arg());
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=list_control_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }
}
