package com.uxplima.uxmessentials.persistence.ledger;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerDailyRewards.PLAYER_DAILY_REWARDS;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqDailyRewardLedger extends JooqRepository implements DailyRewardLedger {

    public JooqDailyRewardLedger(DSLContext dsl) {
        super(dsl);
    }

    @Override
    public boolean claimIfDue(UUID player, long now, long windowMillis) {
        Objects.requireNonNull(player, "player");
        String id = player.toString();
        return write(dsl -> {
            int updated = dsl.update(PLAYER_DAILY_REWARDS)
                    .set(PLAYER_DAILY_REWARDS.CLAIMED_AT, now)
                    .where(PLAYER_DAILY_REWARDS.PLAYER.eq(id))
                    .and(PLAYER_DAILY_REWARDS.CLAIMED_AT.le(now - windowMillis))
                    .execute();
            if (updated == 1) {
                return true;
            }
            return dsl.insertInto(PLAYER_DAILY_REWARDS)
                            .set(PLAYER_DAILY_REWARDS.PLAYER, id)
                            .set(PLAYER_DAILY_REWARDS.CLAIMED_AT, now)
                            .onConflictDoNothing()
                            .execute()
                    == 1;
        });
    }

    @Override
    public void keepLatest(UUID player, long claimedAt) {
        Objects.requireNonNull(player, "player");
        String id = player.toString();
        write(dsl -> {
            int updated = dsl.update(PLAYER_DAILY_REWARDS)
                    .set(PLAYER_DAILY_REWARDS.CLAIMED_AT, claimedAt)
                    .where(PLAYER_DAILY_REWARDS.PLAYER.eq(id))
                    .and(PLAYER_DAILY_REWARDS.CLAIMED_AT.lt(claimedAt))
                    .execute();
            if (updated == 0) {
                dsl.insertInto(PLAYER_DAILY_REWARDS)
                        .set(PLAYER_DAILY_REWARDS.PLAYER, id)
                        .set(PLAYER_DAILY_REWARDS.CLAIMED_AT, claimedAt)
                        .onConflictDoNothing()
                        .execute();
            }
            return null;
        });
    }
}
