package com.uxplima.uxmessentials.shared.display;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

public final class ConditionParser {

    private ConditionParser() {}

    public static DisplayCondition parse(@Nullable String raw) {
        if (raw == null) {
            return DisplayCondition.always();
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return DisplayCondition.always();
        }
        return parseExpression(trimmed);
    }

    private static DisplayCondition parseExpression(String expr) {
        List<String> orParts = splitTopLevel(expr, "||");
        if (orParts.size() > 1) {
            return new DisplayCondition.Any(parseEach(orParts));
        }
        List<String> andParts = splitAnd(expr);
        if (andParts.size() > 1) {
            return new DisplayCondition.All(parseEach(andParts));
        }
        return parseAtom(expr.trim());
    }

    private static List<DisplayCondition> parseEach(List<String> parts) {
        List<DisplayCondition> out = new ArrayList<>(parts.size());
        for (String part : parts) {
            out.add(parseExpression(part.trim()));
        }
        return out;
    }

    private static DisplayCondition parseAtom(String atom) {
        if (atom.isEmpty()) {
            return DisplayCondition.never();
        }
        if (atom.startsWith("!")) {
            return new DisplayCondition.Negate(parseExpression(atom.substring(1).trim()));
        }
        DisplayCondition prefixed = parsePrefixed(atom);
        if (prefixed != null) {
            return prefixed;
        }
        DisplayCondition comparison = parseComparison(atom);
        if (comparison != null) {
            return comparison;
        }
        return DisplayCondition.never();
    }

    private static @Nullable DisplayCondition parsePrefixed(String atom) {
        int colon = atom.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        String key = atom.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String value = atom.substring(colon + 1).trim();
        if (value.isEmpty()) {
            return null;
        }
        return switch (key) {
            case "permission", "perm" -> new DisplayCondition.Permission(value);
            case "world" -> new DisplayCondition.World(value);
            case "gamemode", "gm" -> new DisplayCondition.Gamemode(value);
            default -> null;
        };
    }

    private static @Nullable DisplayCondition parseComparison(String atom) {
        for (OperatorToken token : OPERATOR_TOKENS) {
            int idx = token.indexIn(atom);
            if (idx < 0) {
                continue;
            }
            String left = atom.substring(0, idx).trim();
            String right = atom.substring(idx + token.length()).trim();
            if (left.isEmpty() || right.isEmpty()) {
                return null;
            }
            return new DisplayCondition.Compare(left, token.operator(), right);
        }
        return null;
    }

    private static List<String> splitAnd(String expr) {
        List<String> byAmp = splitTopLevel(expr, "&&");
        if (byAmp.size() > 1) {
            return byAmp;
        }
        return splitTopLevel(expr, ",");
    }

    private static List<String> splitTopLevel(String expr, String delimiter) {
        List<String> parts = new ArrayList<>();
        int from = 0;
        int idx;
        while ((idx = expr.indexOf(delimiter, from)) >= 0) {
            parts.add(expr.substring(from, idx));
            from = idx + delimiter.length();
        }
        parts.add(expr.substring(from));
        return parts;
    }

    private record OperatorToken(String literal, DisplayCondition.Operator operator, boolean word) {

        int indexIn(String atom) {
            if (word) {
                int at = atom.indexOf(" " + literal + " ");
                return at < 0 ? -1 : at + 1;
            }
            return atom.indexOf(literal);
        }

        int length() {
            return literal.length();
        }
    }

    private static final List<OperatorToken> OPERATOR_TOKENS = List.of(
            new OperatorToken("!=", DisplayCondition.Operator.NOT_EQUALS, false),
            new OperatorToken(">=", DisplayCondition.Operator.GREATER_OR_EQUAL, false),
            new OperatorToken("<=", DisplayCondition.Operator.LESS_OR_EQUAL, false),
            new OperatorToken("=", DisplayCondition.Operator.EQUALS, false),
            new OperatorToken(">", DisplayCondition.Operator.GREATER, false),
            new OperatorToken("<", DisplayCondition.Operator.LESS, false),
            new OperatorToken("contains", DisplayCondition.Operator.CONTAINS, true));
}
