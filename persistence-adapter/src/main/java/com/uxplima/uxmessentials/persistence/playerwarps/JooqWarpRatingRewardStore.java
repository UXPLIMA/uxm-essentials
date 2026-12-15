package com.uxplima.uxmessentials.persistence.playerwarps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarpRatingRewards.PLAYER_WARP_RATING_REWARDS;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingRewardStore;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqWarpRatingRewardStore extends JooqRepository implements WarpRatingRewardStore {

    public JooqWarpRatingRewardStore(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public boolean hasAwarded(UUID subject, PlayerWarpId warp, String rewardId) {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(rewardId, "rewardId");
        return read(dsl -> dsl.fetchExists(dsl.selectFrom(PLAYER_WARP_RATING_REWARDS)
                .where(PLAYER_WARP_RATING_REWARDS.SUBJECT_UUID.eq(subject.toString()))
                .and(PLAYER_WARP_RATING_REWARDS.WARP_ID.eq(warp.value()))
                .and(PLAYER_WARP_RATING_REWARDS.REWARD_ID.eq(rewardId))));
    }

    @Override
    public void record(UUID subject, PlayerWarpId warp, String rewardId, String kind, Instant at) {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(rewardId, "rewardId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(at, "at");
        long awardedAt = at.toEpochMilli();
        write(dsl -> {
            dsl.insertInto(PLAYER_WARP_RATING_REWARDS)
                    .set(PLAYER_WARP_RATING_REWARDS.SUBJECT_UUID, subject.toString())
                    .set(PLAYER_WARP_RATING_REWARDS.WARP_ID, warp.value())
                    .set(PLAYER_WARP_RATING_REWARDS.REWARD_ID, rewardId)
                    .set(PLAYER_WARP_RATING_REWARDS.KIND, kind)
                    .set(PLAYER_WARP_RATING_REWARDS.AWARDED_AT, awardedAt)
                    .onConflict(
                            PLAYER_WARP_RATING_REWARDS.SUBJECT_UUID,
                            PLAYER_WARP_RATING_REWARDS.WARP_ID,
                            PLAYER_WARP_RATING_REWARDS.REWARD_ID)
                    .doNothing()
                    .execute();
            return null;
        });
    }
}
