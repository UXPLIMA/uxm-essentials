package com.uxplima.uxmessentials.migration.convert.map;

import java.util.Objects;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedHologram(Hologram hologram) {

    public ImportedHologram {
        Objects.requireNonNull(hologram, "hologram");
    }
}
