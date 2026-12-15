package com.uxplima.uxmessentials.playerwarps.adapter.inbound.command;

import java.util.List;

import com.uxplima.uxmessentials.playerwarps.adapter.PlayerWarpServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpCommands {

    private PlayerWarpCommands() {}

    public static List<CommandRegistration> all(PlayerWarpServices services, Messages messages) {
        return List.of(
                new PlayerWarpCommand(services, messages),
                new SetPlayerWarpCommand(services, messages),
                new PlayerWarpsCommand(services, messages));
    }
}
