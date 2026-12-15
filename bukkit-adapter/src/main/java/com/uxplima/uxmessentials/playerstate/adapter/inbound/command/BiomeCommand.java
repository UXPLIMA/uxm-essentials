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
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BiomeCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.BIOME_USE;

    public BiomeCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("biome")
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
        return "Show the biome you are standing in.";
    }

    private int show(CommandContext<CommandSourceStack> ctx) {
        Player player = player(ctx);
        if (player == null) {
            return 0;
        }
        Location location = Objects.requireNonNull(player.getLocation(), "player location");
        String name = player.getWorld()
                .getBiome(location.getBlockX(), location.getBlockY(), location.getBlockZ())
                .getKey()
                .getKey()
                .replace('_', ' ');
        Map<String, String> placeholders = Map.of("biome", name);
        feedback.send(player, PlayerstateMessageKey.BIOME_SHOW, placeholders);
        return Command.SINGLE_SUCCESS;
    }
}
