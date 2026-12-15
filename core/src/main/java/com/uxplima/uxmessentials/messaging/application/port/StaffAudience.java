package com.uxplima.uxmessentials.messaging.application.port;

import java.util.List;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StaffAudience {

    List<PlayerRef> onlineWith(String permissionNode);
}
