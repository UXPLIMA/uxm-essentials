package com.uxplima.uxmessentials.migration.convert.litebans;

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
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcConnection;
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcSource;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansTables;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LiteBansConvert implements Convert {

    private static final SourceId ID = SourceId.of("litebans");
    private static final List<String> SURFACES = List.of("bans", "ip-bans", "mutes", "warns");

    private final LiteBansConfig config;
    private final Logger log;

    public LiteBansConvert(LiteBansConfig config, Logger log) {
        this.config = Objects.requireNonNull(config, "config");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public SourceId id() {
        return ID;
    }

    @Override
    public SourceDescriptor describe() {
        return new SourceDescriptor(
                ID, "LiteBans", "a LiteBans database (JDBC URL, or an H2 file under plugins/LiteBans/)", SURFACES);
    }

    @Override
    public boolean detect(Path sourcePath) {
        Objects.requireNonNull(sourcePath, "sourcePath");
        Optional<JdbcConnection> connection = config.connection();
        if (connection.isPresent() && JdbcSource.canOpen(connection.orElseThrow())) {
            return true;
        }
        return config.h2DataFile().isPresent();
    }

    @Override
    public ImportPlan plan(ImportOptions options) {
        Objects.requireNonNull(options, "options");
        Optional<JdbcConnection> connection = config.connection();
        if (connection.isEmpty()) {
            log.warn("LiteBans import requested but no jdbc-url is configured and no H2 file was found under "
                    + "plugins/LiteBans/; nothing to read");
            return EmptyPlan.INSTANCE;
        }
        LiteBansTables tables = new LiteBansTables(config.tablePrefix());
        return new LiteBansPlan(connection.orElseThrow(), tables, log);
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
