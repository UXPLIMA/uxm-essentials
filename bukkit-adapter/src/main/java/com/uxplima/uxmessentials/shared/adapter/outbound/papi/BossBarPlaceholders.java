package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BossBarPlaceholders {

    boolean visible(PlayerRef who);

    List<String> shown(PlayerRef who);

    Optional<String> remaining(PlayerRef who, String bar);
}
