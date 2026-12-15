package com.uxplima.uxmessentials.shared.application.permission;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class CatalogDefaults {

    private static final String WILDCARD = "*";

    private static final Set<String> FIXED = PermissionCatalog.all().stream()
            .filter(PermissionSpec::registrable)
            .map(PermissionSpec::node)
            .collect(Collectors.toUnmodifiableSet());

    private static final Map<String, List<Shape>> LABELS = index();

    private CatalogDefaults() {}

    public static boolean holds(PermissionHolder holder, String node) {
        Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(node, "node");
        Optional<PermissionDefault> fallback = familyDefault(node);
        if (fallback.isEmpty() || holder.isPermissionSet(node)) {
            return holder.hasPermission(node);
        }
        for (int dot = node.lastIndexOf('.'); dot > 0; dot = node.lastIndexOf('.', dot - 1)) {
            String wildcard = node.substring(0, dot + 1) + WILDCARD;
            if (holder.isPermissionSet(wildcard)) {
                return holder.hasPermission(wildcard);
            }
        }
        if (holder.isPermissionSet(WILDCARD)) {
            return holder.hasPermission(WILDCARD);
        }
        return switch (fallback.get()) {
            case TRUE -> true;
            case FALSE -> false;
            case OP -> holder.isOp();
            case NOT_OP -> !holder.isOp();
        };
    }

    public static Optional<PermissionDefault> familyDefault(String node) {
        Objects.requireNonNull(node, "node");
        if (!node.startsWith(SharedPermissions.NAMESPACE) || FIXED.contains(node)) {
            return Optional.empty();
        }
        for (int dot = node.lastIndexOf('.'); dot > 0; dot = node.lastIndexOf('.', dot - 1)) {
            List<Shape> shapes = LABELS.get(node.substring(0, dot + 1));
            if (shapes == null) {
                continue;
            }
            for (Shape shape : shapes) {
                if (shape.matches(node)) {
                    return Optional.of(shape.fallback());
                }
            }
        }
        return Optional.empty();
    }

    private static Map<String, List<Shape>> index() {
        Map<String, List<Shape>> byAnchor = new HashMap<>();
        for (PermissionSpec spec : PermissionCatalog.all()) {
            if (spec.shape() != PermissionShape.LABEL) {
                continue;
            }
            Shape shape = Shape.of(spec);
            String anchor = shape.prefix().substring(0, shape.prefix().lastIndexOf('.') + 1);
            byAnchor.computeIfAbsent(anchor, unused -> new ArrayList<>()).add(shape);
        }
        Map<String, List<Shape>> frozen = new HashMap<>();
        byAnchor.forEach((anchor, shapes) -> frozen.put(
                anchor,
                shapes.stream()
                        .sorted(Comparator.comparingInt(
                                        (Shape shape) -> shape.prefix().length())
                                .reversed())
                        .toList()));
        return Map.copyOf(frozen);
    }

    private record Shape(String prefix, String suffix, PermissionDefault fallback) {

        static Shape of(PermissionSpec spec) {
            String node = spec.node();
            int open = node.indexOf('<');
            int close = node.indexOf('>', open);
            return new Shape(node.substring(0, open), node.substring(close + 1), spec.fallback());
        }

        boolean matches(String node) {
            return node.length() > prefix.length() + suffix.length()
                    && node.startsWith(prefix)
                    && node.endsWith(suffix);
        }
    }
}
