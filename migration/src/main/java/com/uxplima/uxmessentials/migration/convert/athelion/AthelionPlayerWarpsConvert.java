package com.uxplima.uxmessentials.migration.convert.athelion;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.athelion.map.AthelionWarpMapper;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AthelionPlayerWarpsConvert implements Convert {

    private static final SourceId ID = SourceId.of("athelionplayerwarps");
    private static final List<String> SURFACES = List.of("player-warps");

    private final Path dataFile;
    private final AthelionWarpMapper mapper;
    private final Logger log;

    public AthelionPlayerWarpsConvert(WorldNameResolver worlds, Path dataFile, Logger log) {
        this.dataFile = Objects.requireNonNull(dataFile, "dataFile");
        this.mapper = new AthelionWarpMapper(Objects.requireNonNull(worlds, "worlds"));
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(
                ID, "Athelion PlayerWarps", "plugins/PlayerWarps/data.yml (Athelion's dev.revivalo plugin)", SURFACES);
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        return Files.isRegularFile(dataFile);
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        return new AthelionPlayerWarpsPlan(dataFile, mapper, log);
    }
}
