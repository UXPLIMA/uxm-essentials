package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.OptionalInt;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface NpcPlaceholders {

    int total();

    int owned(PlayerRef who);

    OptionalInt limit(PlayerRef who);
}
