package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitClickCommandRunner implements ClickCommandRunner {

    @Override
    public void runAsConsole(String command) {
        Objects.requireNonNull(command, "command");
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    @Override
    public void runAsPlayer(Player player, String command) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(command, "command");
        player.performCommand(command);
    }

    @Override
    public void runAsPlayerOp(Player player, String command) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(command, "command");
        boolean wasOp = player.isOp();
        try {
            if (!wasOp) {
                player.setOp(true);
            }
            player.performCommand(command);
        } finally {
            if (!wasOp) {
                player.setOp(false);
            }
        }
    }
}
