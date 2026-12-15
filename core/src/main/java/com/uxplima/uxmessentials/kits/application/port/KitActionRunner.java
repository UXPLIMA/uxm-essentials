package com.uxplima.uxmessentials.kits.application.port;

import java.util.List;

import com.uxplima.uxmessentials.kits.domain.KitAction;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitActionRunner {

    void run(PlayerRef who, KitDefinition kit, List<KitAction> actions);
}
