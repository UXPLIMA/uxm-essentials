package com.uxplima.uxmessentials.migration.convert.fancyholograms;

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
public final class FancyHologramsConvert implements Convert {

    private static final SourceId ID = SourceId.of("fancyholograms");

    private final Path hologramsFile;
    private final HologramMapper mapper;

    public FancyHologramsConvert(WorldNameResolver worlds, Path hologramsFile) {
        this.hologramsFile = Objects.requireNonNull(hologramsFile, "hologramsFile");
        this.mapper = new HologramMapper(worlds);
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(ID, "FancyHolograms", "plugins/FancyHolograms/holograms.yml", List.of("holograms"));
    }

    @Override
    public boolean detect(Path sourcePath) {
        return Files.isRegularFile(hologramsFile);
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new FancyHologramsPlan(hologramsFile, mapper);
    }
}
