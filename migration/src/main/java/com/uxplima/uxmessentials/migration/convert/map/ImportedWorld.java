package com.uxplima.uxmessentials.migration.convert.map;

import java.util.Objects;

import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedWorld(ManagedWorld world) {

    public ImportedWorld {
        Objects.requireNonNull(world, "world");
    }
}
