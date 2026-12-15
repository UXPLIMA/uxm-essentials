package com.uxplima.uxmessentials.staff.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffModeStore {

    boolean isActive(PlayerRef who);

    void setActive(PlayerRef who, String modeName);

    void clear(PlayerRef who);
}
