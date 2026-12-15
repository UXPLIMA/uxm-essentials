package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ItemworldPlaceholders {

    List<String> powertool(PlayerRef who);

    boolean powertoolEnabled(PlayerRef who);

    boolean unlimitedPlacement(PlayerRef who);
}
