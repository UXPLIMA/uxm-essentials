package com.uxplima.uxmessentials.nametags.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface NametagVanish {

    NametagVanish ALWAYS_VISIBLE = (viewer, wearer) -> true;

    boolean canSee(PlayerRef viewer, PlayerRef wearer);
}
