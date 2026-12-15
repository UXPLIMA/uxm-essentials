package com.uxplima.uxmessentials.kits.domain;

import java.util.Objects;
import java.util.Optional;

public record KitRequirement(String left, RequirementOperator operator, String right) {

    public KitRequirement {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(right, "right");
        left = left.strip();
        right = right.strip();
        if (left.isBlank()) {
            throw new IllegalArgumentException("kit requirement left operand must not be blank");
        }
        if (right.isBlank()) {
            throw new IllegalArgumentException("kit requirement right operand must not be blank");
        }
    }

    public static Optional<KitRequirement> parse(String entry) {
        Objects.requireNonNull(entry, "entry");
        String text = entry.strip();
        for (int i = 1; i < text.length() - 1; i++) {
            String token = tokenAt(text, i);
            if (token == null) {
                continue;
            }
            String left = text.substring(0, i).strip();
            String right = text.substring(i + token.length()).strip();
            Optional<RequirementOperator> op = RequirementOperator.parse(token);
            if (op.isEmpty() || left.isBlank() || right.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new KitRequirement(left, op.get(), right));
        }
        return Optional.empty();
    }

    @org.jspecify.annotations.Nullable private static String tokenAt(String text, int i) {
        for (String token : TWO_CHAR_TOKENS) {
            if (text.regionMatches(i, token, 0, token.length())) {
                return token;
            }
        }
        char c = text.charAt(i);
        return (c == '>' || c == '<') ? String.valueOf(c) : null;
    }

    private static final String[] TWO_CHAR_TOKENS = {">=", "<=", "==", "!="};

    public String asText() {
        return left + " " + operator.token() + " " + right;
    }
}
