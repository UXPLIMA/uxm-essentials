package com.uxplima.uxmessentials.migration.convert.decentholograms.parse;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record DhHologram(String name, String world, double x, double y, double z, List<String> lines) {

    public DhHologram {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(world, "world");
        lines = List.copyOf(lines);
    }
}
