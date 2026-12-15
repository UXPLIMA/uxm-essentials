package com.uxplima.uxmessentials.persistence.worlds;

import static com.uxplima.uxmessentials.persistence.jooq.tables.World.WORLD;
import static com.uxplima.uxmessentials.persistence.jooq.tables.WorldClaim.WORLD_CLAIM;
import static com.uxplima.uxmessentials.persistence.jooq.tables.WorldSetting.WORLD_SETTING;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.WorldRecord;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.WorldSettingRecord;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import org.jooq.DSLContext;
import org.jooq.Record2;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class WorldServerClaimer extends JooqRepository {

    public record Claims(boolean ran, List<String> claimed, List<String> conflicting) {

        public Claims {
            claimed = List.copyOf(claimed);
            conflicting = List.copyOf(conflicting);
        }

        static Claims alreadyRan() {
            return new Claims(false, List.of(), List.of());
        }

        public boolean isEmpty() {
            return claimed.isEmpty();
        }
    }

    private final Clock clock;

    public WorldServerClaimer(DSLContext dsl) {
        this(dsl, Clock.systemUTC());
    }

    public WorldServerClaimer(DSLContext dsl, Clock clock) {
        super(dsl);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static Claims claimPresent(
            Persistence persistence, String serverId, Collection<String> present, Map<String, String> uids) {
        Objects.requireNonNull(persistence, "persistence");
        return new WorldServerClaimer(persistence.dsl()).claimPresent(serverId, present, uids);
    }

    public static Claims adoptLoaded(Persistence persistence, String serverId, Map<String, String> loadedUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new WorldServerClaimer(persistence.dsl()).adoptLoaded(serverId, loadedUids);
    }

    public static boolean claimNamed(Persistence persistence, String serverId, String name) {
        Objects.requireNonNull(persistence, "persistence");
        return new WorldServerClaimer(persistence.dsl()).claimNamed(serverId, name);
    }

    public static boolean keeps(Persistence persistence, String serverId, String name) {
        Objects.requireNonNull(persistence, "persistence");
        return new WorldServerClaimer(persistence.dsl()).keeps(serverId, name);
    }

    public static int rename(Persistence persistence, String from, String to) {
        Objects.requireNonNull(persistence, "persistence");
        return new WorldServerClaimer(persistence.dsl()).rename(from, to);
    }

    public Claims claimPresent(String serverId, Collection<String> present, Map<String, String> uids) {
        requireClaimable(serverId);
        Objects.requireNonNull(present, "present");
        Objects.requireNonNull(uids, "uids");
        Set<String> here = Set.copyOf(present);
        return write(dsl -> {
            if (hasRun(dsl, serverId)) {
                return Claims.alreadyRan();
            }
            markRun(dsl, serverId);
            Set<String> kept = keptBy(dsl, serverId);
            List<String> claimed = new ArrayList<>();
            List<String> conflicting = new ArrayList<>();
            for (Record2<String, String> row : dsl.select(WORLD.NAME, WORLD.UID)
                    .from(WORLD)
                    .where(WORLD.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                    .orderBy(WORLD.NAME)
                    .fetch()) {
                String name = row.value1();
                if (kept.contains(name) || !here.contains(name)) {
                    continue;
                }
                Optional<String> uid = Optional.ofNullable(uids.get(name));
                if (copy(dsl, serverId, name, uid)) {
                    claimed.add(name);
                    if (conflicts(row.value2(), uid)) {
                        conflicting.add(name);
                    }
                }
            }
            return new Claims(true, claimed, conflicting);
        });
    }

    public boolean hasRun(String serverId) {
        Objects.requireNonNull(serverId, "serverId");
        return read(dsl -> hasRun(dsl, serverId));
    }

    public boolean claimNamed(String serverId, String name) {
        requireClaimable(serverId);
        Objects.requireNonNull(name, "name");
        return write(dsl -> !keptBy(dsl, serverId).contains(name) && copy(dsl, serverId, name, Optional.empty()));
    }

    public boolean keeps(String serverId, String name) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(name, "name");
        return read(dsl -> keptBy(dsl, serverId).contains(name));
    }

    public Claims adoptLoaded(String serverId, Map<String, String> loadedUids) {
        requireClaimable(serverId);
        Objects.requireNonNull(loadedUids, "loadedUids");
        if (loadedUids.isEmpty()) {
            return new Claims(true, List.of(), List.of());
        }
        return write(dsl -> {
            Set<String> kept = keptBy(dsl, serverId);
            List<String> adopted = new ArrayList<>();
            List<String> conflicting = new ArrayList<>();
            for (Record2<String, String> row : dsl.select(WORLD.NAME, WORLD.UID)
                    .from(WORLD)
                    .where(WORLD.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                    .and(WORLD.NAME.in(loadedUids.keySet()))
                    .orderBy(WORLD.NAME)
                    .fetch()) {
                String name = row.value1();
                Optional<String> uid = Optional.ofNullable(loadedUids.get(name));
                if (!kept.contains(name) && copy(dsl, serverId, name, uid)) {
                    adopted.add(name);
                    if (conflicts(row.value2(), uid)) {
                        conflicting.add(name);
                    }
                }
            }
            return new Claims(true, adopted, conflicting);
        });
    }

    private static boolean conflicts(@Nullable String templateUid, Optional<String> uid) {
        return templateUid != null && uid.isPresent() && !uid.get().equals(templateUid);
    }

    public int rename(String from, String to) {
        requireClaimable(from);
        Objects.requireNonNull(to, "to");
        if (to.isBlank()) {
            throw new IllegalArgumentException("worlds cannot be moved to a blank server");
        }
        if (from.equals(to)) {
            return 0;
        }
        return write(dsl -> {
            List<String> names = dsl.select(WORLD.NAME)
                    .from(WORLD)
                    .where(WORLD.SERVER_ID.eq(from))
                    .orderBy(WORLD.NAME)
                    .fetch(WORLD.NAME);
            if (to.equals(NetworkWorld.UNSCOPED) && !names.isEmpty()) {
                dropTemplates(dsl, names);
            }
            if (hasRun(dsl, from)) {
                if (!to.equals(NetworkWorld.UNSCOPED) && !hasRun(dsl, to)) {
                    markRun(dsl, to);
                }
                dsl.deleteFrom(WORLD_CLAIM)
                        .where(WORLD_CLAIM.SERVER_ID.eq(from))
                        .execute();
            }
            return move(dsl, from, to, names).size();
        });
    }

    private static boolean hasRun(DSLContext dsl, String serverId) {
        return dsl.fetchExists(WORLD_CLAIM, WORLD_CLAIM.SERVER_ID.eq(serverId));
    }

    private void markRun(DSLContext dsl, String serverId) {
        dsl.insertInto(WORLD_CLAIM)
                .set(WORLD_CLAIM.SERVER_ID, serverId)
                .set(WORLD_CLAIM.CLAIMED_AT, clock.millis())
                .execute();
    }

    private static void dropTemplates(DSLContext dsl, Collection<String> names) {
        dsl.deleteFrom(WORLD_SETTING)
                .where(WORLD_SETTING.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                .and(WORLD_SETTING.WORLD_NAME.in(names))
                .execute();
        dsl.deleteFrom(WORLD)
                .where(WORLD.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                .and(WORLD.NAME.in(names))
                .execute();
    }

    private static boolean copy(DSLContext dsl, String serverId, String name, Optional<String> uid) {
        Optional<WorldRecord> source = dsl.selectFrom(WORLD)
                .where(WORLD.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                .and(WORLD.NAME.eq(name))
                .fetchOptional();
        if (source.isEmpty()) {
            return false;
        }
        WorldRecord copy = source.get().copy();
        copy.setServerId(serverId);
        copy.setName(name);
        copy.setUid(uid.orElse(null));
        dsl.insertInto(WORLD).set(copy).execute();
        dsl.deleteFrom(WORLD_SETTING)
                .where(WORLD_SETTING.SERVER_ID.eq(serverId))
                .and(WORLD_SETTING.WORLD_NAME.eq(name))
                .execute();
        for (WorldSettingRecord setting : dsl.selectFrom(WORLD_SETTING)
                .where(WORLD_SETTING.SERVER_ID.eq(NetworkWorld.UNSCOPED))
                .and(WORLD_SETTING.WORLD_NAME.eq(name))
                .fetch()) {
            dsl.insertInto(WORLD_SETTING)
                    .set(WORLD_SETTING.SERVER_ID, serverId)
                    .set(WORLD_SETTING.WORLD_NAME, name)
                    .set(WORLD_SETTING.SETTING_KEY, setting.getSettingKey())
                    .set(WORLD_SETTING.SETTING_VALUE, setting.getSettingValue())
                    .execute();
        }
        return true;
    }

    private static List<String> move(DSLContext dsl, String from, String to, List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }
        Set<String> before = keptBy(dsl, to);
        List<String> wanted =
                names.stream().filter(name -> !before.contains(name)).toList();
        if (wanted.isEmpty()) {
            return List.of();
        }
        dsl.update(WORLD)
                .set(WORLD.SERVER_ID, to)
                .where(WORLD.SERVER_ID.eq(from))
                .and(WORLD.NAME.in(wanted))
                .execute();
        Set<String> after = keptBy(dsl, to);
        List<String> moved = wanted.stream().filter(after::contains).toList();
        if (moved.isEmpty()) {
            return List.of();
        }
        dsl.deleteFrom(WORLD_SETTING)
                .where(WORLD_SETTING.SERVER_ID.eq(to))
                .and(WORLD_SETTING.WORLD_NAME.in(moved))
                .execute();
        dsl.update(WORLD_SETTING)
                .set(WORLD_SETTING.SERVER_ID, to)
                .where(WORLD_SETTING.SERVER_ID.eq(from))
                .and(WORLD_SETTING.WORLD_NAME.in(moved))
                .execute();
        return moved;
    }

    private static Set<String> keptBy(DSLContext dsl, String serverId) {
        return new HashSet<>(dsl.select(WORLD.NAME)
                .from(WORLD)
                .where(WORLD.SERVER_ID.eq(serverId))
                .fetch(WORLD.NAME));
    }

    private static void requireClaimable(String serverId) {
        Objects.requireNonNull(serverId, "serverId");
        if (serverId.isBlank() || serverId.equals(NetworkWorld.UNSCOPED)) {
            throw new IllegalArgumentException("a world cannot be claimed for the server '" + serverId + "'");
        }
    }
}
