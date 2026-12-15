package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffPlaceholders {

    boolean inStaffMode(PlayerRef who);

    int onlineStaffCount();
}
