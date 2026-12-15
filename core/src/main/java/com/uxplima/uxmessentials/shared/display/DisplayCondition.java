package com.uxplima.uxmessentials.shared.display;

import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

public sealed interface DisplayCondition
        permits DisplayCondition.Always,
                DisplayCondition.Never,
                DisplayCondition.Permission,
                DisplayCondition.World,
                DisplayCondition.Gamemode,
                DisplayCondition.Compare,
                DisplayCondition.Negate,
                DisplayCondition.All,
                DisplayCondition.Any {

    boolean matches(ConditionContext ctx);

    static DisplayCondition always() {
        return Always.INSTANCE;
    }

    static DisplayCondition never() {
        return Never.INSTANCE;
    }

    record Always() implements DisplayCondition {
        static final Always INSTANCE = new Always();

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return true;
        }
    }

    record Never() implements DisplayCondition {
        static final Never INSTANCE = new Never();

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return false;
        }
    }

    record Permission(String node) implements DisplayCondition {
        public Permission {
            Objects.requireNonNull(node, "node");
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return ctx.hasPermission().test(node);
        }
    }

    record World(String name) implements DisplayCondition {
        public World {
            Objects.requireNonNull(name, "name");
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return name.equalsIgnoreCase(ctx.worldName());
        }
    }

    record Gamemode(String mode) implements DisplayCondition {
        public Gamemode {
            Objects.requireNonNull(mode, "mode");
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return mode.equalsIgnoreCase(ctx.gamemode());
        }
    }

    enum Operator {
        EQUALS,
        NOT_EQUALS,
        GREATER_OR_EQUAL,
        LESS_OR_EQUAL,
        GREATER,
        LESS,
        CONTAINS
    }

    record Compare(String left, Operator op, String right) implements DisplayCondition {
        public Compare {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(op, "op");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            String l = ctx.resolvePlaceholders().apply(left);
            String r = ctx.resolvePlaceholders().apply(right);
            l = l == null ? "" : l;
            r = r == null ? "" : r;
            OptionalDouble ln = parseNumber(l);
            OptionalDouble rn = parseNumber(r);
            if (ln.isPresent() && rn.isPresent()) {
                return compareNumeric(ln.getAsDouble(), rn.getAsDouble());
            }
            return compareString(l, r);
        }

        private boolean compareNumeric(double l, double r) {
            return switch (op) {
                case EQUALS -> l == r;
                case NOT_EQUALS -> l != r;
                case GREATER_OR_EQUAL -> l >= r;
                case LESS_OR_EQUAL -> l <= r;
                case GREATER -> l > r;
                case LESS -> l < r;
                case CONTAINS -> Double.toString(l).contains(Double.toString(r));
            };
        }

        private boolean compareString(String l, String r) {
            return switch (op) {
                case EQUALS -> l.equals(r);
                case NOT_EQUALS -> !l.equals(r);
                case CONTAINS -> l.contains(r);
                case GREATER_OR_EQUAL, LESS_OR_EQUAL, GREATER, LESS -> false;
            };
        }

        private static OptionalDouble parseNumber(String s) {
            String t = s.trim();
            if (t.isEmpty()) {
                return OptionalDouble.empty();
            }
            try {
                return OptionalDouble.of(Double.parseDouble(t));
            } catch (NumberFormatException ignored) {
                return OptionalDouble.empty();
            }
        }
    }

    record Negate(DisplayCondition inner) implements DisplayCondition {
        public Negate {
            Objects.requireNonNull(inner, "inner");
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return !inner.matches(ctx);
        }
    }

    record All(List<DisplayCondition> conditions) implements DisplayCondition {
        public All {
            Objects.requireNonNull(conditions, "conditions");
            conditions = List.copyOf(conditions);
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return conditions.stream().allMatch(c -> c.matches(ctx));
        }
    }

    record Any(List<DisplayCondition> conditions) implements DisplayCondition {
        public Any {
            Objects.requireNonNull(conditions, "conditions");
            conditions = List.copyOf(conditions);
        }

        @Override
        public boolean matches(ConditionContext ctx) {
            Objects.requireNonNull(ctx, "ctx");
            return conditions.stream().anyMatch(c -> c.matches(ctx));
        }
    }
}
