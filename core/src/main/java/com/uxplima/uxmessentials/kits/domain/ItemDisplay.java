package com.uxplima.uxmessentials.kits.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ItemDisplay(Optional<String> material, Optional<String> name, List<String> lore) {

    private static final ItemDisplay EMPTY = new ItemDisplay(Optional.empty(), Optional.empty(), List.of());

    public ItemDisplay {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        lore = List.copyOf(lore);
    }

    public static ItemDisplay empty() {
        return EMPTY;
    }
}
