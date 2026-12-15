package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface NametagsPlaceholders {

    Optional<String> format(PlayerRef who);
}
