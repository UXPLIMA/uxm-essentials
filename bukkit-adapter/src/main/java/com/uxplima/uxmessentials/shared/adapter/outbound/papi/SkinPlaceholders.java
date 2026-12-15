package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SkinPlaceholders {

    Optional<String> source(PlayerRef who);

    Optional<String> value(PlayerRef who);

    Optional<String> model(PlayerRef who);
}
