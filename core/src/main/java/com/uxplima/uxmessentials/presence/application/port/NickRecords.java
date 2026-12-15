package com.uxplima.uxmessentials.presence.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.presence.domain.NickState;

public interface NickRecords {

    NickState read(UUID player);

    NickWrite write(UUID player, long version, String nick);

    List<UUID> holders(String nick);
}
