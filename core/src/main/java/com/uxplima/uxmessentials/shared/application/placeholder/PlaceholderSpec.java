package com.uxplima.uxmessentials.shared.application.placeholder;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.Nullable;

public record PlaceholderSpec(
        String key,
        String description,
        String example,
        PlaceholderShape shape,
        PlaceholderScope scope,
        Optional<ModuleId> owner,
        boolean markup) {

    public static final String PREFIX = "uxm_essentials_";

    public PlaceholderSpec {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(example, "example");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(owner, "owner");
        if (key.isBlank()) {
            throw new IllegalArgumentException("a placeholder needs a key");
        }
        if (!key.equals(key.toLowerCase(java.util.Locale.ROOT))) {
            throw new IllegalArgumentException("keys are resolved lower-cased, so declare them that way: " + key);
        }
        if (description.isBlank()) {
            throw new IllegalArgumentException("key " + key + " needs a description an operator can act on");
        }
        if (example.isBlank()) {
            throw new IllegalArgumentException("key " + key + " needs an example of what it renders");
        }
        if ((shape == PlaceholderShape.FAMILY) != key.contains("<")) {
            throw new IllegalArgumentException("key " + key + " and shape " + shape + " disagree about its segment");
        }
    }

    public PlaceholderSpec(
            String key,
            String description,
            String example,
            PlaceholderShape shape,
            PlaceholderScope scope,
            Optional<ModuleId> owner) {
        this(key, description, example, shape, scope, owner, false);
    }

    public PlaceholderSpec operatorMarkup() {
        return new PlaceholderSpec(key, description, example, shape, scope, owner, true);
    }

    public static PlaceholderSpec of(
            String key, String description, String example, PlaceholderScope scope, ModuleId owner) {
        return new PlaceholderSpec(key, description, example, PlaceholderShape.FIXED, scope, Optional.of(owner));
    }

    public static PlaceholderSpec family(
            String key, String description, String example, PlaceholderScope scope, ModuleId owner) {
        return new PlaceholderSpec(key, description, example, PlaceholderShape.FAMILY, scope, Optional.of(owner));
    }

    public static PlaceholderSpec shared(String key, String description, String example, PlaceholderScope scope) {
        return new PlaceholderSpec(key, description, example, PlaceholderShape.FIXED, scope, Optional.empty());
    }

    public static PlaceholderSpec sharedFamily(String key, String description, String example, PlaceholderScope scope) {
        return new PlaceholderSpec(key, description, example, PlaceholderShape.FAMILY, scope, Optional.empty());
    }

    public String area() {
        return owner.map(ModuleId::value).orElse("shared");
    }

    public String placeholder() {
        return (scope == PlaceholderScope.RELATIONAL ? "%rel_" : "%") + PREFIX + key + "%";
    }

    public boolean relational() {
        return scope == PlaceholderScope.RELATIONAL;
    }

    public String sampled(String sample) {
        Objects.requireNonNull(sample, "sample");
        StringBuilder out = new StringBuilder();
        int index = 0;
        while (index < key.length()) {
            char character = key.charAt(index);
            if (character != '<') {
                out.append(character);
                index++;
                continue;
            }
            int close = key.indexOf('>', index);
            if (close < 0) {
                out.append(key, index, key.length());
                break;
            }
            out.append(numeric(key.substring(index + 1, close)) ? "1" : sample);
            index = close + 1;
        }
        return out.toString();
    }

    public boolean covers(@Nullable String candidate) {
        if (candidate == null) {
            return false;
        }
        if (shape == PlaceholderShape.FIXED) {
            return key.equals(candidate);
        }
        return candidate.startsWith(head());
    }

    public String head() {
        int open = key.indexOf('<');
        return open < 0 ? key : key.substring(0, open);
    }

    private static boolean numeric(String segment) {
        return segment.equals("n") || segment.equals("rank") || segment.equals("index");
    }
}
