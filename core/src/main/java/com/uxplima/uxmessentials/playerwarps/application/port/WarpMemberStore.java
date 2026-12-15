package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.WarpMember;
import com.uxplima.uxmessentials.playerwarps.domain.WarpRole;

public interface WarpMemberStore {

    void put(PlayerWarpId warp, WarpMember member);

    void remove(PlayerWarpId warp, UUID player);

    Optional<WarpRole> roleOf(PlayerWarpId warp, UUID player);

    List<WarpMember> list(PlayerWarpId warp);
}
