package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SurvivalPlaceholders {

    boolean active(PlayerRef who, Mechanic mechanic);

    boolean enabled(Mechanic mechanic);

    enum Mechanic {
        TREE_FELLER,
        VEINMINER,
        FARM_PROTECT,
        AUTO_PICKUP,
        AUTO_SMELT,
        AUTO_SELL,
        AUTO_TOOL
    }
}
