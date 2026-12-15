package com.uxplima.uxmessentials.communication.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record MessagePolicy(PolicyMode mode, Ordering ordering, List<String> templates) {

    public MessagePolicy {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(ordering, "ordering");
        templates = List.copyOf(Objects.requireNonNull(templates, "templates"));
        if (mode == PolicyMode.CUSTOM && templates.isEmpty()) {
            throw new IllegalArgumentException("a CUSTOM policy must declare at least one template");
        }
    }

    public static MessagePolicy vanilla() {
        return new MessagePolicy(PolicyMode.DEFAULT, Ordering.SEQUENTIAL, List.of());
    }

    public static MessagePolicy disabled() {
        return new MessagePolicy(PolicyMode.DISABLE, Ordering.SEQUENTIAL, List.of());
    }

    public static MessagePolicy custom(Ordering ordering, List<String> templates) {
        return new MessagePolicy(PolicyMode.CUSTOM, ordering, templates);
    }

    public boolean rendersTemplate() {
        return mode == PolicyMode.CUSTOM;
    }

    public boolean suppressesVanilla() {
        return mode == PolicyMode.DISABLE;
    }

    public int templateCount() {
        return templates.size();
    }

    public Optional<String> select(int selectionIndex) {
        if (!rendersTemplate()) {
            return Optional.empty();
        }
        if (selectionIndex < 0) {
            throw new IllegalArgumentException("selection index must not be negative: " + selectionIndex);
        }
        int bounded = ordering == Ordering.SEQUENTIAL
                ? selectionIndex % templates.size()
                : Math.min(selectionIndex, templates.size() - 1);
        return Optional.of(templates.get(bounded));
    }
}
