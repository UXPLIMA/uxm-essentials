package com.uxplima.uxmessentials.migration.convert.multiverse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.multiverse.map.MultiverseWorldMapper;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MultiverseConvert implements Convert {

    private static final SourceId ID = SourceId.of("multiverse");
    private static final List<String> SURFACES = List.of("worlds");

    private final Path worldsFile;
    private final MultiverseWorldMapper mapper;
    private final Logger log;

    public MultiverseConvert(Path worldsFile, Clock clock, Logger log) {
        this.worldsFile = Objects.requireNonNull(worldsFile, "worldsFile");
        this.mapper = new MultiverseWorldMapper(Objects.requireNonNull(clock, "clock"));
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(ID, "Multiverse-Core", "plugins/Multiverse-Core/worlds.yml", SURFACES);
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        return Files.isRegularFile(worldsFile);
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new MultiversePlan(worldsFile, mapper, log);
    }
}
