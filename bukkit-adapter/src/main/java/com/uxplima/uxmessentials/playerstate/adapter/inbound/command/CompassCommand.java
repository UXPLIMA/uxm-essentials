package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CompassCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.COMPASS_USE;

    private static final MessageKey[] DIRECTIONS = {
        PlayerstateMessageKey.COMPASS_SOUTH,
        PlayerstateMessageKey.COMPASS_SOUTH_WEST,
        PlayerstateMessageKey.COMPASS_WEST,
        PlayerstateMessageKey.COMPASS_NORTH_WEST,
        PlayerstateMessageKey.COMPASS_NORTH,
        PlayerstateMessageKey.COMPASS_NORTH_EAST,
        PlayerstateMessageKey.COMPASS_EAST,
        PlayerstateMessageKey.COMPASS_SOUTH_EAST,
    };

    public CompassCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("compass")
                .requires(Gate.permission(PERMISSION))
                .executes(this::show)
                .build();
    }

    @Override
    public List<String> aliases() {
        return List.of();
    }

    @Override
    public String description() {
        return "Show the direction you are facing.";
    }

    private int show(CommandContext<CommandSourceStack> ctx) {
        Player player = player(ctx);
        if (player == null) {
            return 0;
        }
        Location location = Objects.requireNonNull(player.getLocation(), "player location");
        float yaw = location.getYaw();
        int eighth = Math.round(yaw / 45f) & 7;
        String direction = messages.fragment(ref(player), DIRECTIONS[eighth], Map.of());
        Map<String, String> placeholders = Map.of("direction", direction, "degrees", String.valueOf(Math.round(yaw)));
        feedback.send(player, PlayerstateMessageKey.COMPASS_SHOW, placeholders);
        return Command.SINGLE_SUCCESS;
    }
}
