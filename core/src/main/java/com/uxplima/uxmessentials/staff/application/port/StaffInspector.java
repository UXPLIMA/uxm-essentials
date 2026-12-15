package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffInspector {

    StaffInspector NONE = (looker, target) -> {};

    void inspect(PlayerRef looker, PlayerRef target);
}
