package com.uxplima.uxmessentials.ranks.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RankActionRunner {

    boolean run(PlayerRef who, List<String> actionLines);
}
