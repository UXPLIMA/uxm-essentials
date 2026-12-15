package com.uxplima.uxmessentials.migration.convert.litebans;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.migration.ImportPlan;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcConnection;
import com.uxplima.uxmessentials.migration.convert.jdbc.JdbcSource;
import com.uxplima.uxmessentials.migration.convert.jdbc.RowMapper;
import com.uxplima.uxmessentials.migration.convert.litebans.map.LiteBansAccounts;
import com.uxplima.uxmessentials.migration.convert.litebans.map.LiteBansBanMapper;
import com.uxplima.uxmessentials.migration.convert.litebans.map.LiteBansMuteMapper;
import com.uxplima.uxmessentials.migration.convert.litebans.map.LiteBansWarnMapper;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRow;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansRowReaders;
import com.uxplima.uxmessentials.migration.convert.litebans.parse.LiteBansTables;
import com.uxplima.uxmessentials.migration.convert.map.ImportedAccount;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LiteBansPlan implements ImportPlan {

    private final JdbcConnection connection;
    private final LiteBansTables tables;
    private final Logger log;

    LiteBansPlan(JdbcConnection connection, LiteBansTables tables, Logger log) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public Stream<ImportRecord> records() {
        Map<UUID, ImportedAccount> accounts =
                LiteBansAccounts.latest(rows(tables.selectHistory(), LiteBansRowReaders.history()));
        Function<UUID, Optional<String>> names =
                uuid -> Optional.ofNullable(accounts.get(uuid)).map(ImportedAccount::name);
        LiteBansBanMapper banMapper = new LiteBansBanMapper(names);
        LiteBansMuteMapper muteMapper = new LiteBansMuteMapper(names);
        LiteBansWarnMapper warnMapper = new LiteBansWarnMapper(names);
        Stream<ImportRecord> known = accounts.values().stream().map(ImportRecord.AccountRecord::new);
        Stream<ImportRecord> bans =
                table(() -> rows(tables.selectBans(), LiteBansRowReaders.punishment()), banMapper::map);
        Stream<ImportRecord> mutes =
                table(() -> rows(tables.selectMutes(), LiteBansRowReaders.punishment()), muteMapper::map);
        Stream<ImportRecord> warns =
                table(() -> rows(tables.selectWarnings(), LiteBansRowReaders.warning()), warnMapper::map);
        return Stream.concat(known, Stream.concat(bans, Stream.concat(mutes, warns)));
    }

    private Stream<ImportRecord> table(
            Supplier<List<LiteBansRow>> query, java.util.function.Function<LiteBansRow, Optional<ImportRecord>> map) {
        return Stream.<Supplier<List<LiteBansRow>>>of(query)
                .flatMap(deferred -> deferred.get().stream())
                .filter(LiteBansRow::active)
                .flatMap(row -> mapRow(row, map));
    }

    private Stream<ImportRecord> mapRow(
            LiteBansRow row, java.util.function.Function<LiteBansRow, Optional<ImportRecord>> map) {
        try {
            return map.apply(row).stream();
        } catch (RuntimeException badRow) {
            log.warn("skipping a malformed LiteBans row: {}", String.valueOf(badRow.getMessage()));
            return Stream.empty();
        }
    }

    private <T> List<T> rows(String sql, RowMapper<T> reader) {
        try {
            return JdbcSource.query(connection, sql, reader);
        } catch (SQLException unreadable) {
            log.warn("LiteBans query failed, skipping table: {}", String.valueOf(unreadable.getMessage()));
            return List.of();
        }
    }

    @Override
    public void close() {}
}
