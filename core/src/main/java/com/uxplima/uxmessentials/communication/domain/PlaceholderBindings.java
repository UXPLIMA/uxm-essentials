package com.uxplima.uxmessentials.communication.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class PlaceholderBindings {

    private final Map<String, String> tokens;

    private PlaceholderBindings(Map<String, String> tokens) {
        this.tokens = new LinkedHashMap<>(Objects.requireNonNull(tokens, "tokens"));
    }

    public static PlaceholderBindings empty() {
        return new PlaceholderBindings(Map.of());
    }

    public static PlaceholderBindings of(Map<String, String> tokens) {
        return new PlaceholderBindings(tokens);
    }

    public PlaceholderBindings with(String token, String value) {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(value, "value");
        Map<String, String> next = new LinkedHashMap<>(tokens);
        next.put(token, value);
        return new PlaceholderBindings(next);
    }

    public String apply(String template) {
        Objects.requireNonNull(template, "template");
        StringBuilder result = new StringBuilder(template.length() + 16);
        int from = 0;
        while (from < template.length()) {
            int open = template.indexOf('{', from);
            int close = open < 0 ? -1 : template.indexOf('}', open + 1);
            if (close < 0) {
                break;
            }
            String value = tokens.get(template.substring(open + 1, close));
            if (value == null) {
                result.append(template, from, open + 1);
                from = open + 1;
                continue;
            }
            result.append(template, from, open).append(value);
            from = close + 1;
        }
        return result.append(template, from, template.length()).toString();
    }

    public Map<String, String> asMap() {
        return Map.copyOf(tokens);
    }
}
