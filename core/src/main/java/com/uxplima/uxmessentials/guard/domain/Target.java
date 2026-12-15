package com.uxplima.uxmessentials.guard.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public sealed interface Target {

    int rank();

    default boolean dynamic() {
        return false;
    }

    String text();

    record Everyone() implements Target {
        @Override
        public int rank() {
            return 2;
        }

        @Override
        public String text() {
            return "everyone";
        }
    }

    record NonMember() implements Target {
        @Override
        public int rank() {
            return 0;
        }

        @Override
        public String text() {
            return "nonmember";
        }
    }

    record Role(RoleName role) implements Target {
        public Role {
            Objects.requireNonNull(role, "role");
        }

        @Override
        public int rank() {
            return 0;
        }

        @Override
        public String text() {
            return "role:" + role.value();
        }
    }

    record Permission(String node) implements Target {
        public Permission {
            Objects.requireNonNull(node, "node");
            if (node.isBlank() || node.chars().anyMatch(Character::isWhitespace)) {
                throw new IllegalArgumentException("not a permission node: " + node);
            }
        }

        @Override
        public int rank() {
            return 1;
        }

        @Override
        public boolean dynamic() {
            return true;
        }

        @Override
        public String text() {
            return "perm:" + node;
        }
    }

    record Condition(String expression) implements Target {
        public Condition {
            Objects.requireNonNull(expression, "expression");
            if (expression.isBlank()) {
                throw new IllegalArgumentException("condition must not be blank");
            }
        }

        @Override
        public int rank() {
            return 1;
        }

        @Override
        public boolean dynamic() {
            return true;
        }

        @Override
        public String text() {
            return "cond:" + expression;
        }
    }

    static Optional<Target> parse(String raw) {
        String text = Objects.requireNonNull(raw, "raw").strip();
        String lower = text.toLowerCase(Locale.ROOT);
        try {
            if (lower.equals("everyone") || lower.equals("herkes") || lower.equals("all")) {
                return Optional.of(new Everyone());
            }
            if (lower.equals("nonmember") || lower.equals("nonmembers") || lower.equals("yabanci")) {
                return Optional.of(new NonMember());
            }
            if (lower.startsWith("role:") || lower.startsWith("rol:")) {
                return Optional.of(new Role(RoleName.of(text.substring(text.indexOf(':') + 1))));
            }
            if (lower.startsWith("perm:")) {
                return Optional.of(new Permission(text.substring(5)));
            }
            if (lower.startsWith("cond:")) {
                return Optional.of(new Condition(text.substring(5)));
            }
            return Optional.of(new Role(RoleName.of(text)));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }
}
