package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Objects;

import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface CommandPermissionView {

    boolean canSee(Player player, String label);

    static CommandPermissionView allowingAll() {
        return (player, label) -> true;
    }

    static CommandPermissionView backedBy(CommandMap commandMap) {
        Objects.requireNonNull(commandMap, "commandMap");
        return (player, label) -> {
            Command command = commandMap.getCommand(label);
            return command == null || command.testPermissionSilent(player);
        };
    }
}
