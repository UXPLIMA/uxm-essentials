package com.uxplima.uxmessentials.persistence.playerwarps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpBans.PLAYER_WARP_BANS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpFavourites.PLAYER_WARP_FAVOURITES;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpMembers.PLAYER_WARP_MEMBERS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpPayments.PLAYER_WARP_PAYMENTS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpPendingTeleports.PLAYER_WARP_PENDING_TELEPORTS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpRatingRewards.PLAYER_WARP_RATING_REWARDS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpRatings.PLAYER_WARP_RATINGS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpVisits.PLAYER_WARP_VISITS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpWhitelist.PLAYER_WARP_WHITELIST;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarps.PLAYER_WARPS;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.PlayerWarpsRecord;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentArchiveCursor;
import com.uxplima.uxmessentials.playerwarps.application.port.RentReminderCandidate;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqPlayerWarpRepository extends JooqRepository implements PlayerWarpRepository {

    private final Function<UUID, String> names;
    private final LongSupplier randomSort;

    public JooqPlayerWarpRepository(DSLContext dsl) {
        this(dsl, UUID::toString);
    }

    public JooqPlayerWarpRepository(DSLContext dsl, Function<UUID, String> names) {
        this(dsl, names, () -> ThreadLocalRandom.current().nextLong());
    }

    public JooqPlayerWarpRepository(DSLContext dsl, Function<UUID, String> names, LongSupplier randomSort) {
        super(dsl);
        this.names = Objects.requireNonNull(names, "names");
        this.randomSort = Objects.requireNonNull(randomSort, "randomSort");
    }

    @Override
    public Optional<PlayerWarp> findByName(PlayerWarpName name) {
        Objects.requireNonNull(name, "name");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.NAME.eq(name.value()))
                .fetchOptional()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public Optional<PlayerWarp> findById(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .fetchOptional()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public List<PlayerWarp> ownedBy(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.OWNER.eq(owner.uuid().toString()))
                .orderBy(PLAYER_WARPS.CREATED_AT.asc(), PLAYER_WARPS.ID.asc())
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public List<PlayerWarp> publicOwnedBy(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.OWNER.eq(owner.uuid().toString()))
                .and(PLAYER_WARPS.STATUS.eq(WarpStatus.ACTIVE.name()))
                .and(PLAYER_WARPS.ACCESS.eq(WarpAccess.PUBLIC.name()))
                .orderBy(PLAYER_WARPS.CREATED_AT.asc(), PLAYER_WARPS.ID.asc())
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public List<PlayerWarp> all() {
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .orderBy(PLAYER_WARPS.OWNER.asc(), PLAYER_WARPS.CREATED_AT.asc(), PLAYER_WARPS.ID.asc())
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public int count(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return read(dsl ->
                dsl.fetchCount(PLAYER_WARPS, PLAYER_WARPS.OWNER.eq(owner.uuid().toString())));
    }

    @Override
    public boolean existsByName(PlayerWarpName name) {
        Objects.requireNonNull(name, "name");
        return read(dsl -> dsl.fetchExists(PLAYER_WARPS, PLAYER_WARPS.NAME.eq(name.value())));
    }

    @Override
    public PlayerWarpId save(PlayerWarp warp) {
        Objects.requireNonNull(warp, "warp");
        return write(dsl -> warp.id().map(id -> update(dsl, warp, id)).orElseGet(() -> insert(dsl, warp)));
    }

    @Override
    public void deleteById(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        long key = id.value();
        write(dsl -> {
            deleteSideRows(dsl, key);
            return dsl.deleteFrom(PLAYER_WARPS).where(PLAYER_WARPS.ID.eq(key)).execute();
        });
    }

    @Override
    public void recordVisit(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.VISIT_COUNT, PLAYER_WARPS.VISIT_COUNT.add(1L))
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute());
    }

    @Override
    public void updateRating(PlayerWarpId id, RatingSummary summary) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(summary, "summary");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.RATING_SUM, summary.sum())
                .set(PLAYER_WARPS.RATING_COUNT, summary.count())
                .set(PLAYER_WARPS.RATING_AVERAGE, summary.average())
                .set(PLAYER_WARPS.RATING_SCORE, summary.score())
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute());
    }

    @Override
    public void refreshFavouriteCount(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .set(
                        PLAYER_WARPS.FAVOURITE_COUNT,
                        DSL.selectCount()
                                .from(PLAYER_WARP_FAVOURITES)
                                .where(PLAYER_WARP_FAVOURITES.WARP_ID.eq(id.value())))
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute());
    }

    @Override
    public List<PlayerWarp> dueForRent(Instant now, int limit) {
        Objects.requireNonNull(now, "now");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.STATUS.eq(WarpStatus.ACTIVE.name()))
                .and(PLAYER_WARPS.RENT_PAID_UNTIL.isNotNull())
                .and(PLAYER_WARPS.RENT_PAID_UNTIL.le(now.toEpochMilli()))
                .orderBy(PLAYER_WARPS.RENT_PAID_UNTIL.asc(), PLAYER_WARPS.ID.asc())
                .limit(limit)
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public List<PlayerWarp> suspendedForRent(int limit) {
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.STATUS.eq(WarpStatus.SUSPENDED.name()))
                .orderBy(PLAYER_WARPS.RENT_ARCHIVE_AFTER.asc(), PLAYER_WARPS.ID.asc())
                .limit(limit)
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public List<PlayerWarp> archivedForRent(Instant cutoff, Optional<RentArchiveCursor> after, int limit) {
        Objects.requireNonNull(cutoff, "cutoff");
        Objects.requireNonNull(after, "after");
        long millis = cutoff.toEpochMilli();
        Condition past = after.map(cursor -> PLAYER_WARPS
                        .RENT_ARCHIVE_AFTER
                        .gt(cursor.archiveAfter().toEpochMilli())
                        .or(PLAYER_WARPS
                                .RENT_ARCHIVE_AFTER
                                .eq(cursor.archiveAfter().toEpochMilli())
                                .and(PLAYER_WARPS.ID.gt(cursor.id().value()))))
                .orElse(DSL.noCondition());
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.STATUS.eq(WarpStatus.ARCHIVED.name()))
                .and(PLAYER_WARPS.RENT_ARCHIVE_AFTER.isNotNull())
                .and(PLAYER_WARPS.RENT_ARCHIVE_AFTER.le(millis))
                .and(PLAYER_WARPS.UPDATED_AT.le(millis))
                .and(past)
                .orderBy(PLAYER_WARPS.RENT_ARCHIVE_AFTER.asc(), PLAYER_WARPS.ID.asc())
                .limit(limit)
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public boolean deleteIfArchivedForRent(PlayerWarpId id, Instant cutoff) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cutoff, "cutoff");
        long key = id.value();
        long millis = cutoff.toEpochMilli();
        return write(dsl -> {
            int deleted = dsl.deleteFrom(PLAYER_WARPS)
                    .where(PLAYER_WARPS.ID.eq(key))
                    .and(PLAYER_WARPS.STATUS.eq(WarpStatus.ARCHIVED.name()))
                    .and(PLAYER_WARPS.RENT_ARCHIVE_AFTER.isNotNull())
                    .and(PLAYER_WARPS.RENT_ARCHIVE_AFTER.le(millis))
                    .and(PLAYER_WARPS.UPDATED_AT.le(millis))
                    .and(PLAYER_WARPS.EARNED_AMOUNT.le(BigDecimal.ZERO))
                    .execute();
            if (deleted != 1) {
                return false;
            }
            deleteSideRows(dsl, key);
            return true;
        });
    }

    @Override
    public List<RentReminderCandidate> remindableForRent(Instant now, Instant horizon, int maxStage, int limit) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(horizon, "horizon");
        return read(dsl -> dsl.select(
                        PLAYER_WARPS.ID,
                        PLAYER_WARPS.OWNER,
                        PLAYER_WARPS.OWNER_NAME,
                        PLAYER_WARPS.NAME,
                        PLAYER_WARPS.RENT_PAID_UNTIL,
                        PLAYER_WARPS.RENT_REMINDED_STAGE)
                .from(PLAYER_WARPS)
                .where(PLAYER_WARPS.STATUS.eq(WarpStatus.ACTIVE.name()))
                .and(PLAYER_WARPS.RENT_PAID_UNTIL.isNotNull())
                .and(PLAYER_WARPS.RENT_PAID_UNTIL.gt(now.toEpochMilli()))
                .and(PLAYER_WARPS.RENT_PAID_UNTIL.le(horizon.toEpochMilli()))
                .and(PLAYER_WARPS.RENT_REMINDED_STAGE.lt(maxStage))
                .orderBy(PLAYER_WARPS.RENT_PAID_UNTIL.asc(), PLAYER_WARPS.ID.asc())
                .limit(limit)
                .fetch()
                .map(this::toReminderCandidate));
    }

    @Override
    public void markRentReminded(PlayerWarpId id, int stage) {
        Objects.requireNonNull(id, "id");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.RENT_REMINDED_STAGE, stage)
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute());
    }

    @Override
    public Optional<Instant> sponsorCooldownUntil(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        return read(dsl -> dsl.select(PLAYER_WARPS.SPONSOR_COOLDOWN_UNTIL)
                .from(PLAYER_WARPS)
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .fetchOptional(PLAYER_WARPS.SPONSOR_COOLDOWN_UNTIL)
                .filter(Objects::nonNull)
                .map(Instant::ofEpochMilli));
    }

    @Override
    public int activeSponsorCount(PlayerRef owner, Instant now) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(now, "now");
        return read(dsl -> dsl.fetchCount(
                PLAYER_WARPS,
                PLAYER_WARPS
                        .OWNER
                        .eq(owner.uuid().toString())
                        .and(PLAYER_WARPS.SPONSORED_UNTIL.isNotNull())
                        .and(PLAYER_WARPS.SPONSORED_UNTIL.gt(now.toEpochMilli()))));
    }

    @Override
    public Set<Integer> activeSponsorSlots(Instant now) {
        Objects.requireNonNull(now, "now");
        return read(dsl -> dsl.select(PLAYER_WARPS.SPONSOR_SLOT)
                .from(PLAYER_WARPS)
                .where(PLAYER_WARPS.SPONSOR_SLOT.isNotNull())
                .and(PLAYER_WARPS.SPONSORED_UNTIL.isNotNull())
                .and(PLAYER_WARPS.SPONSORED_UNTIL.gt(now.toEpochMilli()))
                .fetchSet(PLAYER_WARPS.SPONSOR_SLOT));
    }

    @Override
    public List<PlayerWarp> expiredSponsorships(Instant now, int limit) {
        Objects.requireNonNull(now, "now");
        return read(dsl -> dsl.selectFrom(PLAYER_WARPS)
                .where(PLAYER_WARPS.SPONSOR_SLOT.isNotNull())
                .and(PLAYER_WARPS.SPONSORED_UNTIL.isNotNull())
                .and(PLAYER_WARPS.SPONSORED_UNTIL.le(now.toEpochMilli()))
                .orderBy(PLAYER_WARPS.SPONSORED_UNTIL.asc(), PLAYER_WARPS.ID.asc())
                .limit(limit)
                .fetch()
                .map(row -> PlayerWarpRows.toPlayerWarp(row, names)));
    }

    @Override
    public void expireSponsorship(PlayerWarpId id, Instant cooldownUntil) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cooldownUntil, "cooldownUntil");
        write(dsl -> dsl.update(PLAYER_WARPS)
                .setNull(PLAYER_WARPS.SPONSOR_SLOT)
                .set(PLAYER_WARPS.SPONSOR_COOLDOWN_UNTIL, cooldownUntil.toEpochMilli())
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute());
    }

    private RentReminderCandidate toReminderCandidate(
            org.jooq.Record6<Long, String, String, String, Long, Integer> row) {
        UUID ownerUuid = UUID.fromString(row.value2());
        String ownerName = row.value3() != null ? row.value3() : names.apply(ownerUuid);
        return new RentReminderCandidate(
                PlayerWarpId.of(row.value1()),
                new PlayerRef(ownerUuid, ownerName),
                PlayerWarpName.of(row.value4()),
                Instant.ofEpochMilli(row.value5()),
                row.value6());
    }

    private PlayerWarpId insert(DSLContext dsl, PlayerWarp warp) {
        long id = nextId(dsl);
        PlayerWarpsRecord record = dsl.newRecord(PLAYER_WARPS);
        PlayerWarpRows.apply(record, warp);
        record.setId(id);
        record.setRandomSort(randomSort.getAsLong());
        dsl.insertInto(PLAYER_WARPS).set(record).execute();
        return PlayerWarpId.of(id);
    }

    private PlayerWarpId update(DSLContext dsl, PlayerWarp warp, PlayerWarpId id) {
        PlayerWarpsRecord record = dsl.newRecord(PLAYER_WARPS);
        PlayerWarpRows.apply(record, warp);
        dsl.update(PLAYER_WARPS)
                .set(record)
                .where(PLAYER_WARPS.ID.eq(id.value()))
                .execute();
        return id;
    }

    private static void deleteSideRows(DSLContext dsl, long warpId) {
        dsl.deleteFrom(PLAYER_WARP_RATINGS)
                .where(PLAYER_WARP_RATINGS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_VISITS)
                .where(PLAYER_WARP_VISITS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_BANS)
                .where(PLAYER_WARP_BANS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_WHITELIST)
                .where(PLAYER_WARP_WHITELIST.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_MEMBERS)
                .where(PLAYER_WARP_MEMBERS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_FAVOURITES)
                .where(PLAYER_WARP_FAVOURITES.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_PAYMENTS)
                .where(PLAYER_WARP_PAYMENTS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_RATING_REWARDS)
                .where(PLAYER_WARP_RATING_REWARDS.WARP_ID.eq(warpId))
                .execute();
        dsl.deleteFrom(PLAYER_WARP_PENDING_TELEPORTS)
                .where(PLAYER_WARP_PENDING_TELEPORTS.WARP_ID.eq(warpId))
                .execute();
    }

    private static long nextId(DSLContext dsl) {
        Long maxId = dsl.select(DSL.max(PLAYER_WARPS.ID)).from(PLAYER_WARPS).fetchOne(0, Long.class);
        return (maxId == null ? 0L : maxId) + 1L;
    }
}
