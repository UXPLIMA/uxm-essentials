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
import com.uxplima.uxmessentials.playerstate.domain.FreezeDuration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IceCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.ICE_USE;
    private static final int DEFAULT_SECONDS = 7;

    public IceCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.ICE_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("ice")
                .requires(Gate.permission(PERMISSION))
                .executes(this::ice)
                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, FreezeDuration.MAX_SECONDS))
                        .executes(this::ice)
                        .then(PlayerTargets.players("player").executes(this::ice)))
                .build();
    }

    @Override
    public String description() {
        return "Freeze a player for some seconds.";
    }

    private int ice(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        FreezeDuration duration = FreezeDuration.ofSeconds(seconds(ctx));
        for (PlayerRef target : targets) {
            services.freeze().freezeFor(actor(ctx), target, duration);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int seconds(CommandContext<CommandSourceStack> ctx) {
        try {
            return IntegerArgumentType.getInteger(ctx, "seconds");
        } catch (IllegalArgumentException absent) {
            return DEFAULT_SECONDS;
        }
    }
}
