package com.uxplima.uxmessentials.migration.convert.decentholograms;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.decentholograms.map.HologramMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DecentHologramsConvert implements Convert {

    private static final SourceId ID = SourceId.of("decentholograms");

    private final Path hologramsDirectory;
    private final HologramMapper mapper;

    public DecentHologramsConvert(WorldNameResolver worlds, Path hologramsDirectory) {
        this.hologramsDirectory = Objects.requireNonNull(hologramsDirectory, "hologramsDirectory");
        this.mapper = new HologramMapper(worlds);
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(
                ID, "DecentHolograms", "plugins/DecentHolograms with holograms/<name>.yml", List.of("holograms"));
    }

    @Override
    public boolean detect(Path sourcePath) {
        return Files.isDirectory(hologramsDirectory);
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new DecentHologramsPlan(hologramsDirectory, mapper);
    }
}
