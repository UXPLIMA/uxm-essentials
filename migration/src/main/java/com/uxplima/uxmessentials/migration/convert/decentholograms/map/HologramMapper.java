package com.uxplima.uxmessentials.migration.convert.decentholograms.map;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.migration.convert.decentholograms.parse.DhHologram;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.map.ImportedHologram;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramMapper {

    private final WorldNameResolver worlds;

    public HologramMapper(WorldNameResolver worlds) {
        this.worlds = Objects.requireNonNull(worlds, "worlds");
    }

    public Optional<ImportedHologram> map(DhHologram src) {
        Objects.requireNonNull(src, "src");
        return worlds.resolve(src.world()).flatMap(world -> build(world, src));
    }

    private Optional<ImportedHologram> build(WorldRef world, DhHologram src) {
        Optional<HologramName> name = name(src.name());
        if (name.isEmpty()) {
            return Optional.empty();
        }
        List<HologramLine> lines = lines(src.lines());
        if (lines.isEmpty()) {
            return Optional.empty();
        }
        Position location = Position.of(world, src.x(), src.y(), src.z());
        return Optional.of(new ImportedHologram(Hologram.create(name.get(), location, lines, Instant.EPOCH)));
    }

    private static Optional<HologramName> name(String raw) {
        try {
            return Optional.of(HologramName.of(raw));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    private static List<HologramLine> lines(List<String> raw) {
        List<HologramLine> lines = new ArrayList<>();
        for (String line : raw) {
            String stripped = line.strip();
            if (!stripped.isEmpty() && stripped.length() <= HologramLine.MAX_LENGTH) {
                lines.add(new HologramLine(stripped));
            }
        }
        return lines;
    }
}
