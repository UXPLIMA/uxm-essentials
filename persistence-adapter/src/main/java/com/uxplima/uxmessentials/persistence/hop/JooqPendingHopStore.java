package com.uxplima.uxmessentials.persistence.hop;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpPendingTeleports.PLAYER_WARP_PENDING_TELEPORTS;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.PlayerWarpPendingTeleportsRecord;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHopStore;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class JooqPendingHopStore extends JooqRepository implements PendingHopStore {

    private static final long NO_PLAYER_WARP = 0L;

    private static final Map<String, HopKind> EARLIER_NAMES = Map.of("PLAYER", HopKind.PLAYER_REQUEST);

    public JooqPendingHopStore(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public void record(PendingHop pending) {
        Objects.requireNonNull(pending, "pending");
        Row row = Row.of(pending);
        String player = pending.player().toString();
        long requestedAt = pending.requestedAt().toEpochMilli();
        @Nullable BigDecimal amount = pending.charge().map(HopCharge::amount).orElse(null);
        @Nullable String currency = pending.charge().map(HopCharge::currencyId).orElse(null);
        write(dsl -> {
            dsl.insertInto(PLAYER_WARP_PENDING_TELEPORTS)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.PLAYER_UUID, player)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.KIND, row.kind())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.WARP_ID, row.warpId())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.TARGET_REF, row.targetRef())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.SETTLE_TO, row.settleTo())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.TARGET_SERVER, pending.targetServer())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.ORIGIN_SERVER, pending.originServer())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.REQUESTED_AT, requestedAt)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.PAID_AMOUNT, amount)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.PAID_CURRENCY, currency)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.ACCRUE_ON_ARRIVAL, row.accrueOnArrival())
                    .onConflict(PLAYER_WARP_PENDING_TELEPORTS.PLAYER_UUID)
                    .doUpdate()
                    .set(PLAYER_WARP_PENDING_TELEPORTS.KIND, row.kind())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.WARP_ID, row.warpId())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.TARGET_REF, row.targetRef())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.SETTLE_TO, row.settleTo())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.TARGET_SERVER, pending.targetServer())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.ORIGIN_SERVER, pending.originServer())
                    .set(PLAYER_WARP_PENDING_TELEPORTS.REQUESTED_AT, requestedAt)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.PAID_AMOUNT, amount)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.PAID_CURRENCY, currency)
                    .set(PLAYER_WARP_PENDING_TELEPORTS.ACCRUE_ON_ARRIVAL, row.accrueOnArrival())
                    .execute();
            return null;
        });
    }

    @Override
    public Optional<PendingHop> find(UUID player) {
        Objects.requireNonNull(player, "player");
        return read(dsl -> dsl.selectFrom(PLAYER_WARP_PENDING_TELEPORTS)
                .where(PLAYER_WARP_PENDING_TELEPORTS.PLAYER_UUID.eq(player.toString()))
                .fetchOptional()
                .map(JooqPendingHopStore::toPending));
    }

    @Override
    public int clear(PendingHop pending) {
        Objects.requireNonNull(pending, "pending");
        Condition sameTarget = pending.kind() == HopKind.PLAYER_WARP
                ? PLAYER_WARP_PENDING_TELEPORTS.WARP_ID.eq(warpIdOf(pending.target()))
                : PLAYER_WARP_PENDING_TELEPORTS
                        .WARP_ID
                        .eq(NO_PLAYER_WARP)
                        .and(kindIs(pending.kind()))
                        .and(targetIs(pending.target()));
        return write(dsl -> dsl.deleteFrom(PLAYER_WARP_PENDING_TELEPORTS)
                .where(PLAYER_WARP_PENDING_TELEPORTS.PLAYER_UUID.eq(
                        pending.player().toString()))
                .and(sameTarget)
                .and(PLAYER_WARP_PENDING_TELEPORTS.TARGET_SERVER.eq(pending.targetServer()))
                .and(PLAYER_WARP_PENDING_TELEPORTS.REQUESTED_AT.eq(
                        pending.requestedAt().toEpochMilli()))
                .execute());
    }

    private static Condition kindIs(HopKind kind) {
        if (kind != HopKind.UNKNOWN) {
            return PLAYER_WARP_PENDING_TELEPORTS.KIND.in(storedNamesOf(kind));
        }
        List<String> known = Arrays.stream(HopKind.values())
                .filter(each -> each != HopKind.UNKNOWN)
                .flatMap(each -> storedNamesOf(each).stream())
                .toList();
        return PLAYER_WARP_PENDING_TELEPORTS.KIND.notIn(known).or(PLAYER_WARP_PENDING_TELEPORTS.KIND.isNull());
    }

    private static Condition targetIs(String target) {
        if (target.isEmpty()) {
            return PLAYER_WARP_PENDING_TELEPORTS
                    .TARGET_REF
                    .isNull()
                    .or(PLAYER_WARP_PENDING_TELEPORTS.TARGET_REF.eq(target));
        }
        return PLAYER_WARP_PENDING_TELEPORTS.TARGET_REF.eq(target);
    }

    private static PendingHop toPending(PlayerWarpPendingTeleportsRecord row) {
        String target;
        Optional<HopSettlement> settlement;
        HopKind kind;
        if (row.getWarpId() > NO_PLAYER_WARP) {
            kind = HopKind.PLAYER_WARP;
            target = Long.toString(row.getWarpId());
            settlement = isSet(row.getAccrueOnArrival()) ? Optional.of(new HopSettlement(target)) : Optional.empty();
        } else {
            kind = kindOf(row.getKind());
            target = Objects.requireNonNullElse(row.getTargetRef(), "");
            settlement = Optional.ofNullable(row.getSettleTo()).map(HopSettlement::new);
        }
        return new PendingHop(
                UUID.fromString(row.getPlayerUuid()),
                kind,
                target,
                row.getTargetServer(),
                row.getOriginServer(),
                Instant.ofEpochMilli(row.getRequestedAt()),
                chargeOf(row.getPaidAmount(), row.getPaidCurrency()),
                settlement);
    }

    private static List<String> storedNamesOf(HopKind kind) {
        List<String> names = new ArrayList<>();
        names.add(kind.name());
        EARLIER_NAMES.forEach((name, current) -> {
            if (current == kind) {
                names.add(name);
            }
        });
        return names;
    }

    private static HopKind kindOf(@Nullable String stored) {
        if (stored == null) {
            return HopKind.UNKNOWN;
        }
        HopKind earlier = EARLIER_NAMES.get(stored);
        if (earlier != null) {
            return earlier;
        }
        for (HopKind kind : HopKind.values()) {
            if (kind != HopKind.UNKNOWN && kind.name().equals(stored)) {
                return kind;
            }
        }
        return HopKind.UNKNOWN;
    }

    private static boolean isSet(@Nullable Short flag) {
        return flag != null && flag != 0;
    }

    private static Optional<HopCharge> chargeOf(@Nullable BigDecimal amount, @Nullable String currency) {
        if (amount == null || currency == null) {
            return Optional.empty();
        }
        return Optional.of(new HopCharge(amount, currency));
    }

    private static long warpIdOf(String target) {
        long id = Long.parseLong(target);
        if (id <= 0) {
            throw new IllegalArgumentException("a player-warp hop needs a positive warp id: " + target);
        }
        return id;
    }

    private record Row(
            @Nullable String kind,
            long warpId,
            @Nullable String targetRef,
            @Nullable String settleTo,
            short accrueOnArrival) {

        static Row of(PendingHop pending) {
            if (pending.kind() == HopKind.UNKNOWN) {
                throw new IllegalArgumentException("a hop of an unknown kind is only ever read, never recorded");
            }
            Optional<String> payee = pending.settlement().map(HopSettlement::payee);
            if (pending.kind() == HopKind.PLAYER_WARP) {
                if (payee.filter(to -> !to.equals(pending.target())).isPresent()) {
                    throw new IllegalArgumentException("a player-warp hop settles only to its own warp");
                }
                return new Row(null, warpIdOf(pending.target()), null, null, payee.isPresent() ? (short) 1 : 0);
            }
            return new Row(pending.kind().name(), NO_PLAYER_WARP, pending.target(), payee.orElse(null), (short) 0);
        }
    }
}
