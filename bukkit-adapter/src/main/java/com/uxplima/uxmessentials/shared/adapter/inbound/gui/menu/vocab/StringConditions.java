package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.common.base.Splitter;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class StringConditions {

    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");

    private static final Splitter WHITESPACE = Splitter.on(Pattern.compile("\\s+"));

    private StringConditions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        PlaceholderRegistry placeholders = bindings.placeholders();
        bindings.condition("contains", closed("contains", log, (ctx, args) -> contains(ctx, args, placeholders)));
        bindings.condition(
                "equals-ignorecase",
                closed("equals-ignorecase", log, (ctx, args) -> equalsIgnoreCase(ctx, args, placeholders)));
        bindings.condition("regex", closed("regex", log, (ctx, args) -> regex(ctx, args, placeholders)));
        bindings.condition("length", closed("length", log, (ctx, args) -> length(ctx, args, placeholders)));
        bindings.condition("is-integer", closed("is-integer", log, (ctx, args) -> isInteger(ctx, args, placeholders)));
        bindings.condition("is-double", closed("is-double", log, (ctx, args) -> isDouble(ctx, args, placeholders)));
        bindings.condition("is-object", closed("is-object", log, (ctx, args) -> isObject(ctx, args, placeholders)));
    }

    private static BiPredicate<MenuContext, Map<String, String>> closed(
            String condition, Logger log, BiPredicate<MenuContext, Map<String, String>> body) {
        return (ctx, args) -> {
            try {
                return body.test(ctx, args);
            } catch (RuntimeException failure) {
                log.warn("event=menu_string_condition_failed condition={} value={}", condition, value(args));
                return false;
            }
        };
    }

    private static boolean contains(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String[] operands = splitFirst(value(args));
        if (operands.length < 2) {
            return false;
        }
        return expand(operands[0], ctx, placeholders).contains(expand(operands[1], ctx, placeholders));
    }

    private static boolean equalsIgnoreCase(
            MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String[] operands = splitFirst(value(args));
        if (operands.length < 2) {
            return false;
        }
        return expand(operands[0], ctx, placeholders).equalsIgnoreCase(expand(operands[1], ctx, placeholders));
    }

    private static boolean regex(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String[] operands = splitFirst(value(args));
        if (operands.length < 2) {
            return false;
        }
        String subject = expand(operands[0], ctx, placeholders);
        return Pattern.compile(operands[1]).matcher(subject).matches();
    }

    private static boolean length(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        List<String> parts = WHITESPACE.splitToList(value(args).strip());
        if (parts.size() != 3) {
            return false;
        }
        OptionalInt bound = parseInt(parts.get(2));
        if (bound.isEmpty()) {
            return false;
        }
        int length = expand(parts.get(0), ctx, placeholders).length();
        return compareLength(length, parts.get(1), bound.getAsInt());
    }

    private static boolean isInteger(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String operand = expand(value(args).strip(), ctx, placeholders);
        try {
            Integer.parseInt(operand);
            return true;
        } catch (NumberFormatException notAnInteger) {
            return false;
        }
    }

    private static boolean isDouble(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        String operand = expand(value(args).strip(), ctx, placeholders);
        try {
            return Double.isFinite(Double.parseDouble(operand));
        } catch (NumberFormatException notADouble) {
            return false;
        }
    }

    private static boolean isObject(MenuContext ctx, Map<String, String> args, PlaceholderRegistry placeholders) {
        return !expand(value(args).strip(), ctx, placeholders).isBlank();
    }

    private static boolean compareLength(int length, String op, int bound) {
        return switch (op) {
            case ">" -> length > bound;
            case ">=" -> length >= bound;
            case "<" -> length < bound;
            case "<=" -> length <= bound;
            case "==", "=" -> length == bound;
            case "!=" -> length != bound;
            default -> false;
        };
    }

    private static String[] splitFirst(String value) {
        return value.strip().split("\\s+", 2);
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

    private static OptionalInt parseInt(String token) {
        try {
            return OptionalInt.of(Integer.parseInt(token.strip()));
        } catch (NumberFormatException notANumber) {
            return OptionalInt.empty();
        }
    }
}
