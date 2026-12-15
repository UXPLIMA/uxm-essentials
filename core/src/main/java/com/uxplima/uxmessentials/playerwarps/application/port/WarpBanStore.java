package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.BanRecord;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public interface WarpBanStore {

    void ban(PlayerWarpId warp, BanRecord record);

    void unban(PlayerWarpId warp, UUID player);

    Optional<BanRecord> find(PlayerWarpId warp, UUID player);

    List<BanRecord> list(PlayerWarpId warp);

    default boolean isBannedAt(PlayerWarpId warp, UUID player, Instant now) {
        return find(warp, player).map(record -> record.isActiveAt(now)).orElse(false);
    }
}
