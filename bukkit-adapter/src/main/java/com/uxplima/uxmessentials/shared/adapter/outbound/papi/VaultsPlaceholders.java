package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VaultsPlaceholders {

    int count(PlayerRef who);

    int max(PlayerRef who);

    int size(PlayerRef who);
}
