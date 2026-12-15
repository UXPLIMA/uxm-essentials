package com.uxplima.uxmessentials.migration.convert.olzie;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcConnection;
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcSource;
import com.uxplima.uxmessentials.migration.convert.olzie.map.OlzieWarpMapper;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OlziePlayerWarpsConvert implements Convert {

    private static final SourceId ID = SourceId.of("olzieplayerwarps");
    private static final List<String> SURFACES = List.of("player-warps");

    private final OlziePlayerWarpsConfig config;
    private final OlzieWarpMapper mapper;
    private final Logger log;

    public OlziePlayerWarpsConvert(OlziePlayerWarpsConfig config, WorldNameResolver worlds, Logger log) {
        this.config = Objects.requireNonNull(config, "config");
        this.mapper = new OlzieWarpMapper(Objects.requireNonNull(worlds, "worlds"));
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(
                ID,
                "Olzie PlayerWarps",
                "an Olzie PlayerWarps database (JDBC URL, or a SQLite file under plugins/PlayerWarps/data/)",
                SURFACES);
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        return config.connection().map(JdbcSource::canOpen).orElse(false);
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        Optional<JdbcConnection> connection = config.connection();
        if (connection.isEmpty()) {
            log.warn("Olzie PlayerWarps import requested but no jdbc-url is configured and no SQLite file was found "
                    + "under plugins/PlayerWarps/data/; nothing to read");
            return EmptyPlan.INSTANCE;
        }
        return new OlziePlayerWarpsPlan(connection.orElseThrow(), mapper, log);
    }

    private enum EmptyPlan implements ImportPlan {
        INSTANCE;

        @Override
        public Stream<ImportRecord> records() {
            return Stream.empty();
        }

        @Override
        public void close() {}
    }
}
