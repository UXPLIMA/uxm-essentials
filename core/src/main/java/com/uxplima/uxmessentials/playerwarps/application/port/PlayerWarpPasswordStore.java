package com.uxplima.uxmessentials.playerwarps.application.port;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public interface PlayerWarpPasswordStore {

    void set(PlayerWarpId warp, String plaintext);

    void clear(PlayerWarpId warp);

    boolean matches(PlayerWarpId warp, String plaintext);
}
