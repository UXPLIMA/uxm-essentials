package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ScoreboardPlaceholders {

    boolean visible(PlayerRef who);

    Optional<String> board(PlayerRef who);
}
