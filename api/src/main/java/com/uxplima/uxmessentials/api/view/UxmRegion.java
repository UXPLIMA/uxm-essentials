package com.uxplima.uxmessentials.api.view;

import java.util.List;
import java.util.Objects;

public record UxmRegion(
        String world, String id, int priority, List<String> owners, List<String> members, List<UxmRegionFlag> flags) {

    public UxmRegion {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(id, "id");
        owners = List.copyOf(owners);
        members = List.copyOf(members);
        flags = List.copyOf(flags);
    }

    public java.util.Optional<String> flag(String name) {
        Objects.requireNonNull(name, "name");
        return flags.stream()
                .filter(flag -> flag.name().equals(name))
                .map(UxmRegionFlag::value)
                .findFirst();
    }
}
