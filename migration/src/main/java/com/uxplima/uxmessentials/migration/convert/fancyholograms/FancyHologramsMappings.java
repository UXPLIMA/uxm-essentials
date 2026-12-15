package com.uxplima.uxmessentials.migration.convert.fancyholograms;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FancyHologramsMappings {

    private static final List<MappingRow> ROWS = List.of(new MappingRow(
            "holograms.yml#holograms.<name>", "Hologram", "holograms", "HologramMapper", "hologramName"));

    private FancyHologramsMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
