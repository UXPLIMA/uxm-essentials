package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.binding.MenuExecutor;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.eval.ExpressionException;
import com.uxplima.uxmlib.menu.eval.Expressions;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class MenuVocabulary {

    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");

    private static final Splitter COMMAS = Splitter.on(',');

    private MenuVocabulary() {}

    public static void registerActions(MenuBindings bindings, Menus menus, boolean allowConsole, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(log, "log");
        bindings.action("close", ctx -> ctx.player().closeInventory());
        bindings.action("back", ctx -> menus.back(ctx.viewer()));
        bindings.action("open", ctx -> {
            OpenTarget target = OpenTarget.parse(ctx.arg());
            menus.open(ctx.viewer(), target.menu(), null, target.page());
        });
        bindings.action("command", ctx -> ctx.player().performCommand(ctx.arg()));
        bindings.action("console", consoleAction(allowConsole, log));
        bindings.action(
                "message",
                ctx -> ctx.player()
                        .sendMessage(
                                StyledText.render(HudText.lineFor(ctx.player().getUniqueId(), ctx.textArg()))));
        bindings.action("sound", MenuVocabulary::playSound);
    }

    public static void registerConditions(MenuBindings bindings, Permissions permissions, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(log, "log");
        bindings.condition(
                "perm", (ctx, args) -> permissions.has(BukkitRefs.toRef(ctx.viewer()), args.getOrDefault("value", "")));
        bindings.condition("has-prev", (ctx, args) -> ctx.page() > 0);
        bindings.condition("has-next", (ctx, args) -> ctx.page() + 1 < ctx.pageCount());
        bindings.condition("on-page", (ctx, args) -> pageInRanges(ctx.page() + 1, args.getOrDefault("value", "")));
        PlaceholderRegistry placeholders = bindings.placeholders();
        bindings.condition("papi-compare", (ctx, args) -> compare(ctx, args, placeholders));
        bindings.condition("expr", exprCondition(placeholders, log));
    }

    private static BiPredicate<MenuContext, Map<String, String>> exprCondition(
            PlaceholderRegistry placeholders, Logger log) {
        Set<String> warned = ConcurrentHashMap.newKeySet();
        return (ctx, args) -> {
            String expression = expand(args.getOrDefault("value", ""), ctx, placeholders);
            try {
                return Expressions.evaluateBoolean(expression);
            } catch (ExpressionException malformed) {
                if (warned.add(expression)) {
                    log.warn("menu expr condition could not be evaluated: {}", expression);
                }
                return false;
            }
        };
    }

    private static boolean compare(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String left = expand(args.getOrDefault("left", ""), ctx, placeholders);
        String op = args.getOrDefault("op", "=").strip();
        String right = expand(args.getOrDefault("right", ""), ctx, placeholders);
        OptionalDouble leftNum = parseNumber(left);
        OptionalDouble rightNum = parseNumber(right);
        if (leftNum.isPresent() && rightNum.isPresent()) {
            return compareNumeric(leftNum.getAsDouble(), op, rightNum.getAsDouble());
        }
        return switch (op) {
            case "=" -> left.equals(right);
            case "!=" -> !left.equals(right);
            default -> false;
        };
    }

    private static boolean compareNumeric(double left, String op, double right) {
        return switch (op) {
            case "=" -> left == right;
            case "!=" -> left != right;
            case "<" -> left < right;
            case ">" -> left > right;
            case "<=" -> left <= right;
            case ">=" -> left >= right;
            default -> false;
        };
    }

    private static String expand(String operand, MenuContext ctx, PlaceholderRegistry placeholders) {
        Matcher matcher = PLACEHOLDER.matcher(operand);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = placeholders.resolveOrReport(matcher.group(1), ctx).orElse("");
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static OptionalDouble parseNumber(String operand) {
        try {
            return OptionalDouble.of(Double.parseDouble(operand.strip()));
        } catch (NumberFormatException notNumeric) {
            return OptionalDouble.empty();
        }
    }

    public static boolean pageInRanges(int page, String spec) {
        Objects.requireNonNull(spec, "spec");
        for (String token : COMMAS.split(spec)) {
            String range = token.strip();
            if (range.isEmpty()) {
                continue;
            }
            int dash = range.indexOf('-');
            try {
                if (dash < 0 && Integer.parseInt(range) == page) {
                    return true;
                }
                if (dash > 0
                        && page >= Integer.parseInt(range.substring(0, dash).strip())
                        && page <= Integer.parseInt(range.substring(dash + 1).strip())) {
                    return true;
                }
            } catch (NumberFormatException malformed) {
                // ignored
            }
        }
        return false;
    }

    public static void registerPlaceholders(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        MenuText.text(bindings, "player", ctx -> ctx.viewer().getName());
        MenuText.text(bindings, MenuExecutor.KEY, ctx -> MenuExecutor.of(ctx).name());
        MenuText.text(bindings, "page", ctx -> String.valueOf(ctx.page() + 1));
        MenuText.text(bindings, "max_page", ctx -> String.valueOf(ctx.pageCount()));
    }

    private static Consumer<MenuActionContext> consoleAction(boolean allowConsole, Logger log) {
        if (allowConsole) {
            return ctx -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), ctx.arg());
        }
        return ctx ->
                log.warn("menu console action is disabled (custommenus.allow-console=false); ignored: {}", ctx.arg());
    }

    public record OpenTarget(String menu, int page) {

        public OpenTarget {
            Objects.requireNonNull(menu, "menu");
        }

        public static OpenTarget parse(String value) {
            Objects.requireNonNull(value, "value");
            String[] parts = value.strip().split("\\s+", 2);
            int page = parts.length > 1 ? parsePage(parts[1]) : 0;
            return new OpenTarget(parts[0], page);
        }

        private static int parsePage(String token) {
            try {
                return Math.max(0, Integer.parseInt(token.strip()));
            } catch (NumberFormatException notANumber) {
                return 0;
            }
        }
    }

    private static void playSound(MenuActionContext ctx) {
        SoundActions.SoundArg sound = SoundActions.SoundArg.parse(ctx.arg());
        if (sound.key().isBlank()) {
            return;
        }
        var at = Objects.requireNonNull(ctx.player().getLocation(), "player location");
        ctx.player().playSound(at, BukkitRegistryKeys.soundKeyName(sound.key()), sound.volume(), sound.pitch());
    }
}
