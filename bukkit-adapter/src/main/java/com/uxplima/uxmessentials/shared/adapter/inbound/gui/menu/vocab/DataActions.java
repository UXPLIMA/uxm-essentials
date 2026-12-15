package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.adapter.outbound.meta.PlayerMeta;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataStore;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataStore.NumericOp;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class DataActions {

    private DataActions() {}

    public static void register(MenuBindings bindings, PlayerDataStore playerData, PlayerMeta playerMeta, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(playerData, "playerData");
        Objects.requireNonNull(playerMeta, "playerMeta");
        Objects.requireNonNull(log, "log");
        registerData(bindings, playerData, log);
        registerMeta(bindings, playerMeta, log);
    }

    private static void registerData(MenuBindings bindings, PlayerDataStore playerData, Logger log) {
        Consumer<MenuActionContext> set = safe("data-set", log, ctx -> dataSet(ctx, playerData));
        bindings.action("data-set", set);
        bindings.action("set-data", set);
        bindings.action("data-add", safe("data-add", log, ctx -> dataApply(ctx, playerData, NumericOp.ADD, log)));
        bindings.action("data-sub", safe("data-sub", log, ctx -> dataApply(ctx, playerData, NumericOp.SUB, log)));
        bindings.action("data-mul", safe("data-mul", log, ctx -> dataApply(ctx, playerData, NumericOp.MUL, log)));
        bindings.action("data-div", safe("data-div", log, ctx -> dataApply(ctx, playerData, NumericOp.DIV, log)));
        bindings.action("data-remove", safe("data-remove", log, ctx -> dataRemove(ctx, playerData)));
    }

    private static void registerMeta(MenuBindings bindings, PlayerMeta playerMeta, Logger log) {
        bindings.action("meta-set", safe("meta-set", log, ctx -> metaSet(ctx, playerMeta)));
        bindings.action("meta-add", safe("meta-add", log, ctx -> metaAdd(ctx, playerMeta, log)));
        bindings.action("meta-remove", safe("meta-remove", log, ctx -> metaRemove(ctx, playerMeta)));
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_data_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void dataSet(MenuActionContext ctx, PlayerDataStore playerData) {
        KeyValue arg = KeyValue.parse(ctx.arg());
        if (arg.key().isEmpty()) {
            return;
        }
        playerData.set(ctx.viewer().getUniqueId(), arg.key(), arg.value());
    }

    private static void dataApply(MenuActionContext ctx, PlayerDataStore playerData, NumericOp op, Logger log) {
        KeyValue arg = KeyValue.parse(ctx.arg());
        if (arg.key().isEmpty()) {
            return;
        }
        OptionalDouble operand = parseNumber(arg.value());
        if (operand.isEmpty()) {
            log.warn("event=menu_data_skipped action=data-{} reason=malformed_number value={}", op, ctx.arg());
            return;
        }
        playerData.apply(ctx.viewer().getUniqueId(), arg.key(), op, operand.getAsDouble());
    }

    private static void dataRemove(MenuActionContext ctx, PlayerDataStore playerData) {
        String key = ctx.arg().strip();
        if (key.isEmpty()) {
            return;
        }
        playerData.remove(ctx.viewer().getUniqueId(), key);
    }

    private static void metaSet(MenuActionContext ctx, PlayerMeta playerMeta) {
        KeyValue arg = KeyValue.parse(ctx.arg());
        if (arg.key().isEmpty()) {
            return;
        }
        playerMeta.set(ctx.player(), arg.key(), arg.value());
    }

    private static void metaAdd(MenuActionContext ctx, PlayerMeta playerMeta, Logger log) {
        KeyValue arg = KeyValue.parse(ctx.arg());
        if (arg.key().isEmpty()) {
            return;
        }
        OptionalDouble delta = parseNumber(arg.value());
        if (delta.isEmpty()) {
            log.warn("event=menu_data_skipped action=meta-add reason=malformed_number value={}", ctx.arg());
            return;
        }
        playerMeta.add(ctx.player(), arg.key(), delta.getAsDouble());
    }

    private static void metaRemove(MenuActionContext ctx, PlayerMeta playerMeta) {
        String key = ctx.arg().strip();
        if (key.isEmpty()) {
            return;
        }
        playerMeta.remove(ctx.player(), key);
    }

    public static OptionalDouble parseNumber(String token) {
        try {
            double parsed = Double.parseDouble(token.strip());
            return Double.isFinite(parsed) ? OptionalDouble.of(parsed) : OptionalDouble.empty();
        } catch (NumberFormatException notANumber) {
            return OptionalDouble.empty();
        }
    }

    public record KeyValue(String key, String value) {

        public KeyValue {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }

        public static KeyValue parse(String value) {
            Objects.requireNonNull(value, "value");
            String trimmed = value.strip();
            if (trimmed.isEmpty()) {
                return new KeyValue("", "");
            }
            String[] parts = trimmed.split("\\s+", 2);
            return new KeyValue(parts[0], parts.length > 1 ? parts[1] : "");
        }
    }
}
