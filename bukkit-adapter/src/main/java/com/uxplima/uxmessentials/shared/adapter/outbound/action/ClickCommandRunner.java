package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import org.bukkit.entity.Player;

public interface ClickCommandRunner {

    void runAsConsole(String command);

    void runAsPlayer(Player player, String command);

    void runAsPlayerOp(Player player, String command);
}
