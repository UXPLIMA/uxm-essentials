package com.uxplima.uxmessentials.shared.application.permission;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class PermissionCatalog {

    private static final List<PermissionSpec> ALL = Stream.of(
                    SharedPermissions.all(),
                    TeleportPermissions.all(),
                    DestinationPermissions.all(),
                    EconomyPermissions.all(),
                    EnforcementPermissions.all(),
                    SocialPermissions.all(),
                    PlayerstatePermissions.all(),
                    ItemworldPermissions.all(),
                    ContentPermissions.all())
            .flatMap(List::stream)
            .toList();

    private PermissionCatalog() {}

    public static List<PermissionSpec> all() {
        return ALL;
    }

    public static List<PermissionSpec> registrable() {
        return ALL.stream().filter(PermissionSpec::registrable).toList();
    }

    public static List<String> areas() {
        return ALL.stream()
                .map(PermissionSpec::area)
                .distinct()
                .sorted(Comparator.comparing((String area) -> !area.equals("shared"))
                        .thenComparing(area -> area))
                .toList();
    }

    public static List<PermissionSpec> forArea(String area) {
        Objects.requireNonNull(area, "area");
        return ALL.stream().filter(spec -> spec.area().equals(area)).toList();
    }

    public static Optional<PermissionSpec> find(String node) {
        Objects.requireNonNull(node, "node");
        return ALL.stream()
                .filter(PermissionSpec::registrable)
                .filter(spec -> spec.node().equals(node))
                .findFirst()
                .or(() -> ALL.stream()
                        .filter(spec -> !spec.registrable())
                        .filter(spec -> spec.covers(node))
                        .max(Comparator.comparingInt(spec -> spec.prefix().length())));
    }
}
