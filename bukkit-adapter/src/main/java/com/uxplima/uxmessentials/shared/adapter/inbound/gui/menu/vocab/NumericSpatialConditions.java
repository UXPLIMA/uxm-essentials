package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.BiPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.Nullable;

public final class NumericSpatialConditions {

    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");

    private static final Splitter WHITESPACE = Splitter.on(Pattern.compile("\\s+"));

    private NumericSpatialConditions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        PlaceholderRegistry placeholders = bindings.placeholders();
        bindings.condition("compare", closed("compare", log, (ctx, args) -> compare(ctx, args, placeholders)));
        bindings.condition("is-near", closed("is-near", log, NumericSpatialConditions::isNear));
        bindings.condition("cuboid", closed("cuboid", log, NumericSpatialConditions::cuboid));
        bindings.condition("world", closed("world", log, NumericSpatialConditions::world));
    }

    private static BiPredicate<MenuContext, Map<String, String>> closed(
            String condition, Logger log, BiPredicate<MenuContext, Map<String, String>> body) {
        return (ctx, args) -> {
            try {
                return body.test(ctx, args);
            } catch (RuntimeException failure) {
                log.warn("event=menu_numeric_spatial_condition_failed condition={} value={}", condition, value(args));
                return false;
            }
        };
    }

    private static boolean compare(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        List<String> tokens = WHITESPACE.splitToList(value(args).strip());
        if (tokens.size() != 3) {
            return false;
        }
        String left = expand(tokens.get(0), ctx, placeholders);
        String right = expand(tokens.get(2), ctx, placeholders);
        return compareResolved(left, tokens.get(1), right);
    }

    public static boolean compareResolved(String left, String op, String right) {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(op, "op");
        Objects.requireNonNull(right, "right");
        OptionalDouble leftNum = parseNumber(left);
        OptionalDouble rightNum = parseNumber(right);
        if (leftNum.isPresent() && rightNum.isPresent()) {
            return compareNumeric(leftNum.getAsDouble(), op.strip(), rightNum.getAsDouble());
        }
        return compareString(left, op.strip(), right);
    }

    private static boolean isNear(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        double @Nullable [] coords = parseCoords(value(args), 4);
        if (player == null || coords == null) {
            return false;
        }
        Location at = player.getLocation();
        double radius = coords[3];
        if (at == null || radius < 0) {
            return false;
        }
        Location target = new Location(player.getWorld(), coords[0], coords[1], coords[2]);
        return at.distanceSquared(target) <= radius * radius;
    }

    private static boolean cuboid(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        double @Nullable [] c = parseCoords(value(args), 6);
        if (player == null || c == null) {
            return false;
        }
        Location at = player.getLocation();
        if (at == null) {
            return false;
        }
        return within(at.getX(), c[0], c[3]) && within(at.getY(), c[1], c[4]) && within(at.getZ(), c[2], c[5]);
    }

    private static boolean world(MenuContext ctx, Map<String, String> args) {
        Player player = viewer(ctx);
        String name = value(args).strip();
        if (player == null || name.isEmpty()) {
            return false;
        }
        return player.getWorld().getName().equalsIgnoreCase(name);
    }

    private static boolean compareNumeric(double left, String op, double right) {
        return switch (op) {
            case "=", "==" -> left == right;
            case "!=" -> left != right;
            case "<" -> left < right;
            case ">" -> left > right;
            case "<=" -> left <= right;
            case ">=" -> left >= right;
            default -> false;
        };
    }

    private static boolean compareString(String left, String op, String right) {
        return switch (op) {
            case "=", "==" -> left.equals(right);
            case "!=" -> !left.equals(right);
            default -> false;
        };
    }

    private static boolean within(double v, double a, double b) {
        return v >= Math.min(a, b) && v <= Math.max(a, b);
    }

    public static double @Nullable [] parseCoords(String value, int count) {
        Objects.requireNonNull(value, "value");
        List<String> tokens = WHITESPACE.splitToList(value.strip());
        if (tokens.size() != count) {
            return null;
        }
        double[] out = new double[count];
        for (int i = 0; i < count; i++) {
            OptionalDouble parsed = parseNumber(tokens.get(i));
            if (parsed.isEmpty()) {
                return null;
            }
            out[i] = parsed.getAsDouble();
        }
        return out;
    }

    private static @Nullable Player viewer(MenuContext ctx) {
        return Bukkit.getPlayer(ctx.viewer().getUniqueId());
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

    private static String value(Map<String, String> args) {
        return args.getOrDefault("value", "");
    }

    private static OptionalDouble parseNumber(String token) {
        try {
            return OptionalDouble.of(Double.parseDouble(token.strip()));
        } catch (NumberFormatException notNumeric) {
            return OptionalDouble.empty();
        }
    }
}
