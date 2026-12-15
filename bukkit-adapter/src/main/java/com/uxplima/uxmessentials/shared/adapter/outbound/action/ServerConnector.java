package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import org.bukkit.entity.Player;

public interface ServerConnector {

    boolean isAvailable();

    void connect(Player player, String server);
}
