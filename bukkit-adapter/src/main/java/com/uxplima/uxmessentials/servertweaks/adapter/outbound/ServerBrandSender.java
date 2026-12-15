package com.uxplima.uxmessentials.servertweaks.adapter.outbound;

import org.bukkit.entity.Player;

@FunctionalInterface
public interface ServerBrandSender {

    void send(Player player);
}
