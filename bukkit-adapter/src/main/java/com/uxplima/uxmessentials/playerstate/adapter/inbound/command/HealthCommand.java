package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.HealthLevel;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HealthCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.HEALTH_USE;
    private static final int MAX_HEALTH_INPUT = 2048;

    public HealthCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.HEALTH_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("health")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("amount", IntegerArgumentType.integer(0, MAX_HEALTH_INPUT))
                        .executes(this::set)
                        .then(PlayerTargets.players("player").executes(this::set)))
                .build();
    }

    @Override
    public String description() {
        return "Set a player's health.";
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        HealthLevel level = HealthLevel.of(ctx.getArgument("amount", Integer.class));
        for (PlayerRef target : targets) {
            services.health().setFor(actor(ctx), target, level);
        }
        return Command.SINGLE_SUCCESS;
    }
}
