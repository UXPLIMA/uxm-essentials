package com.uxplima.uxmessentials.persistence.lookup;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerNames.PLAYER_NAMES;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.ColumnFit;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerName;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqPlayerNameRepository extends JooqRepository implements PlayerNameRepository {

    private static final int BATCH = 500;

    private static final int NAME_LENGTH = PLAYER_NAMES.NAME.getDataType().length();

    public JooqPlayerNameRepository(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public List<PlayerName> loadRecent(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return read(dsl -> dsl.select(PLAYER_NAMES.UUID, PLAYER_NAMES.NAME, PLAYER_NAMES.LAST_SEEN)
                .from(PLAYER_NAMES)
                .orderBy(PLAYER_NAMES.LAST_SEEN.desc())
                .limit(limit)
                .fetch(row -> new PlayerName(UUID.fromString(row.value1()), row.value2(), row.value3())));
    }

    @Override
    public List<PlayerName> underName(String name, int limit) {
        Objects.requireNonNull(name, "name");
        String lower = name.strip().toLowerCase(Locale.ROOT);
        if (lower.isEmpty() || limit <= 0) {
            return List.of();
        }
        return read(dsl -> dsl.select(PLAYER_NAMES.UUID, PLAYER_NAMES.NAME, PLAYER_NAMES.LAST_SEEN)
                .from(PLAYER_NAMES)
                .where(PLAYER_NAMES.LOWER_NAME.eq(lower))
                .orderBy(PLAYER_NAMES.LAST_SEEN.desc())
                .limit(limit)
                .fetch(row -> new PlayerName(UUID.fromString(row.value1()), row.value2(), row.value3())));
    }

    @Override
    public Optional<PlayerName> byUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return read(dsl -> dsl.select(PLAYER_NAMES.UUID, PLAYER_NAMES.NAME, PLAYER_NAMES.LAST_SEEN)
                .from(PLAYER_NAMES)
                .where(PLAYER_NAMES.UUID.eq(uuid.toString()))
                .fetchOptional(row -> new PlayerName(UUID.fromString(row.value1()), row.value2(), row.value3())));
    }

    @Override
    public void upsert(PlayerName record) {
        Objects.requireNonNull(record, "record");
        if (!indexable(record)) {
            return;
        }
        String lower = record.name().toLowerCase(Locale.ROOT);
        write(dsl -> dsl.insertInto(PLAYER_NAMES)
                .set(PLAYER_NAMES.UUID, record.uuid().toString())
                .set(PLAYER_NAMES.NAME, record.name())
                .set(PLAYER_NAMES.LOWER_NAME, lower)
                .set(PLAYER_NAMES.LAST_SEEN, record.lastSeen())
                .onConflict(PLAYER_NAMES.UUID)
                .doUpdate()
                .set(PLAYER_NAMES.NAME, record.name())
                .set(PLAYER_NAMES.LOWER_NAME, lower)
                .set(PLAYER_NAMES.LAST_SEEN, record.lastSeen())
                .execute());
    }

    public int addMissing(List<PlayerName> records) {
        Objects.requireNonNull(records, "records");
        int added = 0;
        for (int from = 0; from < records.size(); from += BATCH) {
            List<PlayerName> batch = records.subList(from, Math.min(records.size(), from + BATCH));
            added += write(dsl -> {
                var insert = dsl.insertInto(
                        PLAYER_NAMES,
                        PLAYER_NAMES.UUID,
                        PLAYER_NAMES.NAME,
                        PLAYER_NAMES.LOWER_NAME,
                        PLAYER_NAMES.LAST_SEEN);
                boolean any = false;
                for (PlayerName record : batch) {
                    if (!indexable(record)) {
                        continue;
                    }
                    insert = insert.values(
                            record.uuid().toString(),
                            record.name(),
                            record.name().toLowerCase(Locale.ROOT),
                            record.lastSeen());
                    any = true;
                }
                return any ? insert.onConflictDoNothing().execute() : 0;
            });
        }
        return added;
    }

    @Override
    public Set<String> sharedNames() {
        return read(dsl -> Set.copyOf(dsl.select(PLAYER_NAMES.LOWER_NAME)
                .from(PLAYER_NAMES)
                .groupBy(PLAYER_NAMES.LOWER_NAME)
                .having(DSL.count().gt(1))
                .fetch(PLAYER_NAMES.LOWER_NAME)));
    }

    public Set<UUID> knownUuids() {
        return read(dsl -> {
            Set<UUID> known = new HashSet<>();
            for (String id : dsl.select(PLAYER_NAMES.UUID).from(PLAYER_NAMES).fetch(PLAYER_NAMES.UUID)) {
                try {
                    known.add(UUID.fromString(id));
                } catch (IllegalArgumentException malformed) {
                    // ignored
                }
            }
            return known;
        });
    }

    @Override
    public int count() {
        return read(dsl -> dsl.fetchCount(PLAYER_NAMES));
    }

    private static boolean indexable(PlayerName record) {
        String name = record.name();
        return !name.isBlank() && name.length() <= NAME_LENGTH && !ColumnFit.isUuid(name);
    }
}
