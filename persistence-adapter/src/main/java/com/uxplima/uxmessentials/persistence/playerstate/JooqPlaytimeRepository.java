package com.uxplima.uxmessentials.persistence.playerstate;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerstatePlaytime.PLAYERSTATE_PLAYTIME;
import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerstatePlaytimeAdjust.PLAYERSTATE_PLAYTIME_ADJUST;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.playerstate.domain.PlaytimeSummary;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record8;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqPlaytimeRepository extends JooqRepository implements PlaytimeRepository {

    private static final long WEEK_DAYS = 7L;

    private static final long MONTH_DAYS = 30L;

    public JooqPlaytimeRepository(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public void addSeconds(UUID uuid, LocalDate day, long activeDelta, long afkDelta) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(day, "day");
        if (activeDelta < 0 || afkDelta < 0) {
            throw new IllegalArgumentException(
                    "deltas must be non-negative: active=" + activeDelta + " afk=" + afkDelta);
        }
        if (activeDelta == 0 && afkDelta == 0) {
            return;
        }
        String dayText = format(day);
        write(dsl -> {
            dsl.insertInto(PLAYERSTATE_PLAYTIME)
                    .set(PLAYERSTATE_PLAYTIME.UUID, uuid.toString())
                    .set(PLAYERSTATE_PLAYTIME.DAY, dayText)
                    .set(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS, activeDelta)
                    .set(PLAYERSTATE_PLAYTIME.AFK_SECONDS, afkDelta)
                    .onConflict(PLAYERSTATE_PLAYTIME.UUID, PLAYERSTATE_PLAYTIME.DAY)
                    .doUpdate()
                    .set(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS, PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS.plus(activeDelta))
                    .set(PLAYERSTATE_PLAYTIME.AFK_SECONDS, PLAYERSTATE_PLAYTIME.AFK_SECONDS.plus(afkDelta))
                    .execute();
            return null;
        });
    }

    @Override
    public PlaytimeSummary summaryOf(UUID uuid, LocalDate today) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(today, "today");
        String todayText = format(today);
        String weekStart = format(today.minusDays(WEEK_DAYS - 1));
        String monthStart = format(today.minusDays(MONTH_DAYS - 1));
        return read(dsl -> {
            Record8<Long, Long, Long, Long, Long, Long, Long, Long> row = dsl.select(
                            windowed(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(todayText)),
                            windowed(PLAYERSTATE_PLAYTIME.AFK_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(todayText)),
                            windowed(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(weekStart)),
                            windowed(PLAYERSTATE_PLAYTIME.AFK_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(weekStart)),
                            windowed(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(monthStart)),
                            windowed(PLAYERSTATE_PLAYTIME.AFK_SECONDS, PLAYERSTATE_PLAYTIME.DAY.ge(monthStart)),
                            total(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS),
                            total(PLAYERSTATE_PLAYTIME.AFK_SECONDS))
                    .from(PLAYERSTATE_PLAYTIME)
                    .where(PLAYERSTATE_PLAYTIME.UUID.eq(uuid.toString()))
                    .fetchOne();
            long correction = adjustmentOf(dsl, uuid);
            if (row == null) {
                return PlaytimeSummary.empty().withAdjustment(correction);
            }
            return PlaytimeSummary.ofSeconds(
                            seconds(row.value1()),
                            seconds(row.value2()),
                            seconds(row.value3()),
                            seconds(row.value4()),
                            seconds(row.value5()),
                            seconds(row.value6()),
                            seconds(row.value7()),
                            seconds(row.value8()))
                    .withAdjustment(correction);
        });
    }

    @Override
    public Map<UUID, Long> activeTotals() {
        return read(dsl -> {
            Map<UUID, long[]> counted = new HashMap<>();
            dsl.select(
                            PLAYERSTATE_PLAYTIME.UUID,
                            total(PLAYERSTATE_PLAYTIME.ACTIVE_SECONDS),
                            total(PLAYERSTATE_PLAYTIME.AFK_SECONDS))
                    .from(PLAYERSTATE_PLAYTIME)
                    .groupBy(PLAYERSTATE_PLAYTIME.UUID)
                    .forEach(row -> counted.put(
                            UUID.fromString(row.value1()), new long[] {seconds(row.value2()), seconds(row.value3())}));
            Map<UUID, Long> corrections = new HashMap<>();
            dsl.select(PLAYERSTATE_PLAYTIME_ADJUST.UUID, PLAYERSTATE_PLAYTIME_ADJUST.SECONDS)
                    .from(PLAYERSTATE_PLAYTIME_ADJUST)
                    .where(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS.ne(0L))
                    .forEach(row -> corrections.put(UUID.fromString(row.value1()), row.value2()));
            Map<UUID, Long> totals = new HashMap<>();
            java.util.Set<UUID> players = new java.util.HashSet<>(counted.keySet());
            players.addAll(corrections.keySet());
            for (UUID player : players) {
                long[] row = counted.getOrDefault(player, new long[2]);
                long active = PlaytimeSummary.ofSeconds(0, 0, 0, 0, 0, 0, row[0], row[1])
                        .withAdjustment(corrections.getOrDefault(player, 0L))
                        .totalActive()
                        .toSeconds();
                if (active > 0) {
                    totals.put(player, active);
                }
            }
            return Map.copyOf(totals);
        });
    }

    @Override
    public void adjust(UUID uuid, long deltaSeconds) {
        Objects.requireNonNull(uuid, "uuid");
        if (deltaSeconds == 0) {
            return;
        }
        write(dsl -> dsl.insertInto(PLAYERSTATE_PLAYTIME_ADJUST)
                .set(PLAYERSTATE_PLAYTIME_ADJUST.UUID, uuid.toString())
                .set(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS, deltaSeconds)
                .onConflict(PLAYERSTATE_PLAYTIME_ADJUST.UUID)
                .doUpdate()
                .set(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS, PLAYERSTATE_PLAYTIME_ADJUST.SECONDS.plus(deltaSeconds))
                .execute());
    }

    @Override
    public boolean imported(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        return read(dsl -> dsl.fetchExists(
                PLAYERSTATE_PLAYTIME_ADJUST,
                PLAYERSTATE_PLAYTIME_ADJUST.UUID.eq(uuid.toString()).and(PLAYERSTATE_PLAYTIME_ADJUST.IMPORTED.eq((short)
                        1))));
    }

    @Override
    public void markImported(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        write(dsl -> dsl.insertInto(PLAYERSTATE_PLAYTIME_ADJUST)
                .set(PLAYERSTATE_PLAYTIME_ADJUST.UUID, uuid.toString())
                .set(PLAYERSTATE_PLAYTIME_ADJUST.IMPORTED, (short) 1)
                .onConflict(PLAYERSTATE_PLAYTIME_ADJUST.UUID)
                .doUpdate()
                .set(PLAYERSTATE_PLAYTIME_ADJUST.IMPORTED, (short) 1)
                .execute());
    }

    @Override
    public void reset(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        write(dsl -> {
            dsl.deleteFrom(PLAYERSTATE_PLAYTIME)
                    .where(PLAYERSTATE_PLAYTIME.UUID.eq(uuid.toString()))
                    .execute();
            return dsl.update(PLAYERSTATE_PLAYTIME_ADJUST)
                    .set(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS, 0L)
                    .where(PLAYERSTATE_PLAYTIME_ADJUST.UUID.eq(uuid.toString()))
                    .execute();
        });
    }

    @Override
    public void resetAll() {
        write(dsl -> {
            dsl.deleteFrom(PLAYERSTATE_PLAYTIME).execute();
            return dsl.update(PLAYERSTATE_PLAYTIME_ADJUST)
                    .set(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS, 0L)
                    .execute();
        });
    }

    private static long adjustmentOf(DSLContext dsl, UUID uuid) {
        Long stored = dsl.select(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS)
                .from(PLAYERSTATE_PLAYTIME_ADJUST)
                .where(PLAYERSTATE_PLAYTIME_ADJUST.UUID.eq(uuid.toString()))
                .fetchOne(PLAYERSTATE_PLAYTIME_ADJUST.SECONDS);
        return stored == null ? 0L : stored;
    }

    private static Field<Long> windowed(Field<Long> column, org.jooq.Condition inWindow) {
        return org.jooq
                .impl
                .DSL
                .sum(org.jooq.impl.DSL.when(inWindow, column).otherwise(0L))
                .cast(Long.class);
    }

    private static Field<Long> total(Field<Long> column) {
        return org.jooq.impl.DSL.sum(column).cast(Long.class);
    }

    private static long seconds(@org.jspecify.annotations.Nullable Long value) {
        return value == null ? 0L : value;
    }

    private static String format(LocalDate day) {
        return day.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }
}
