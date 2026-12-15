package com.uxplima.uxmessentials.migration.convert.decentholograms;

import java.util.List;

import com.uxplima.uxmessentials.migration.MappingRow;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DecentHologramsMappings {

    private static final List<MappingRow> ROWS =
            List.of(new MappingRow("holograms/<name>.yml", "Hologram", "holograms", "HologramMapper", "hologramName"));

    private DecentHologramsMappings() {}

    public static List<MappingRow> rows() {
        return ROWS;
    }
}
