package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SecurityPlaceholders {

    boolean verifying(PlayerRef who);

    boolean enforced();
}
