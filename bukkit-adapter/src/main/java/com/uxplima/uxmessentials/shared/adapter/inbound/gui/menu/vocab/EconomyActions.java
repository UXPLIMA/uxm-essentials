package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.CurrencyProvider;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.PermissionQuery;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class EconomyActions {

    private EconomyActions() {}

    public static void register(MenuBindings bindings, Currencies currencies, PermissionQuery permissions, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(log, "log");
        registerMoney(bindings, currencies, log);
        registerExperience(bindings, log);
        registerPermission(bindings, permissions, log);
    }

    private static void registerMoney(MenuBindings bindings, Currencies currencies, Logger log) {
        alias(bindings, "give-money", "givemoney", safe("give-money", log, ctx -> giveMoney(ctx, currencies, log)));
        alias(bindings, "take-money", "takemoney", safe("take-money", log, ctx -> takeMoney(ctx, currencies, log)));
        alias(bindings, "set-money", "setmoney", safe("set-money", log, ctx -> setMoney(ctx, currencies, log)));
        bindings.action("give-points", safe("give-points", log, ctx -> givePoints(ctx, currencies, log)));
        bindings.action("take-points", safe("take-points", log, ctx -> takePoints(ctx, currencies, log)));
    }

    private static void registerExperience(MenuBindings bindings, Logger log) {
        alias(bindings, "give-exp", "give-xp", safe("give-exp", log, ctx -> giveExp(ctx, log)));
        alias(bindings, "take-exp", "take-xp", safe("take-exp", log, ctx -> takeExp(ctx, log)));
        alias(bindings, "give-levels", "give-level", safe("give-levels", log, ctx -> giveLevels(ctx, log)));
        alias(bindings, "take-levels", "take-level", safe("take-levels", log, ctx -> takeLevels(ctx, log)));
    }

    private static void registerPermission(MenuBindings bindings, PermissionQuery permissions, Logger log) {
        alias(
                bindings,
                "give-permission",
                "give-perm",
                safe("give-permission", log, ctx -> givePerm(ctx, permissions)));
        alias(
                bindings,
                "take-permission",
                "take-perm",
                safe("take-permission", log, ctx -> takePerm(ctx, permissions)));
    }

    private static void alias(MenuBindings bindings, String id, String alias, Consumer<MenuActionContext> handler) {
        bindings.action(id, handler);
        bindings.action(alias, handler);
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_economy_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void giveMoney(MenuActionContext ctx, Currencies currencies, Logger log) {
        money(ctx, "give-money", log)
                .ifPresent(arg ->
                        currencies.resolve(arg.currency()).deposit(ctx.viewer().getUniqueId(), arg.amount()));
    }

    private static void takeMoney(MenuActionContext ctx, Currencies currencies, Logger log) {
        money(ctx, "take-money", log)
                .ifPresent(arg ->
                        currencies.resolve(arg.currency()).withdraw(ctx.viewer().getUniqueId(), arg.amount()));
    }

    private static void setMoney(MenuActionContext ctx, Currencies currencies, Logger log) {
        money(ctx, "set-money", log).ifPresent(arg -> {
            CurrencyProvider provider = currencies.resolve(arg.currency());
            UUID viewer = ctx.viewer().getUniqueId();
            double delta = arg.amount() - provider.balance(viewer);
            if (delta > 0) {
                provider.deposit(viewer, delta);
            } else if (delta < 0) {
                provider.withdraw(viewer, -delta);
            }
        });
    }

    private static void givePoints(MenuActionContext ctx, Currencies currencies, Logger log) {
        money(ctx, "give-points", log)
                .ifPresent(arg ->
                        currencies.resolve("playerpoints").deposit(ctx.viewer().getUniqueId(), arg.amount()));
    }

    private static void takePoints(MenuActionContext ctx, Currencies currencies, Logger log) {
        money(ctx, "take-points", log)
                .ifPresent(arg ->
                        currencies.resolve("playerpoints").withdraw(ctx.viewer().getUniqueId(), arg.amount()));
    }

    private static Optional<MoneyArg> money(MenuActionContext ctx, String action, Logger log) {
        Optional<MoneyArg> parsed = MoneyArg.parse(ctx.arg());
        if (parsed.isEmpty()) {
            log.warn("event=menu_economy_action_skipped action={} reason=malformed_amount value={}", action, ctx.arg());
        }
        return parsed;
    }

    private static void giveExp(MenuActionContext ctx, Logger log) {
        count(ctx, "give-exp", log).ifPresent(amount -> ctx.player().giveExp(amount));
    }

    private static void takeExp(MenuActionContext ctx, Logger log) {
        count(ctx, "take-exp", log).ifPresent(amount -> {
            Player player = ctx.player();
            int take = Math.min(amount, Math.max(0, player.getTotalExperience()));
            player.giveExp(-take);
        });
    }

    private static void giveLevels(MenuActionContext ctx, Logger log) {
        count(ctx, "give-levels", log).ifPresent(amount -> ctx.player().giveExpLevels(amount));
    }

    private static void takeLevels(MenuActionContext ctx, Logger log) {
        count(ctx, "take-levels", log).ifPresent(amount -> {
            Player player = ctx.player();
            player.setLevel(Math.max(0, player.getLevel() - amount));
        });
    }

    private static OptionalInt count(MenuActionContext ctx, String action, Logger log) {
        OptionalInt parsed = parseCount(ctx.arg());
        if (parsed.isEmpty()) {
            log.warn("event=menu_economy_action_skipped action={} reason=malformed_amount value={}", action, ctx.arg());
        }
        return parsed;
    }

    private static void givePerm(MenuActionContext ctx, PermissionQuery permissions) {
        String node = ctx.arg().strip();
        if (node.isEmpty()) {
            return;
        }
        permissions.add(ctx.viewer().getUniqueId(), node);
    }

    private static void takePerm(MenuActionContext ctx, PermissionQuery permissions) {
        String node = ctx.arg().strip();
        if (node.isEmpty()) {
            return;
        }
        permissions.remove(ctx.viewer().getUniqueId(), node);
    }

    static OptionalInt parseCount(String value) {
        try {
            int amount = Integer.parseInt(value.strip());
            return amount < 0 ? OptionalInt.empty() : OptionalInt.of(amount);
        } catch (NumberFormatException notANumber) {
            return OptionalInt.empty();
        }
    }

    public record MoneyArg(double amount, String currency) {

        public MoneyArg {
            Objects.requireNonNull(currency, "currency");
        }

        public static Optional<MoneyArg> parse(String value) {
            Objects.requireNonNull(value, "value");
            String trimmed = value.strip();
            if (trimmed.isEmpty()) {
                return Optional.empty();
            }
            String[] parts = trimmed.split("\\s+", 2);
            return parseAmount(parts[0]).map(amount -> new MoneyArg(amount, parts.length > 1 ? parts[1].strip() : ""));
        }

        private static Optional<Double> parseAmount(String token) {
            try {
                double amount = Double.parseDouble(token);
                if (amount < 0 || !Double.isFinite(amount)) {
                    return Optional.empty();
                }
                return Optional.of(amount);
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
    }
}
