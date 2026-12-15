package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.Map;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.adapter.outbound.RtpWorldSettings;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SetTprCommand extends TeleportCommandSupport implements CommandRegistration {

    private static final String PERMISSION = TeleportPermissions.TELEPORT_SETTPR;

    public SetTprCommand(TeleportServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("settpr")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("minRange", DoubleArgumentType.doubleArg(0))
                        .then(Commands.argument("maxRange", DoubleArgumentType.doubleArg(1))
                                .executes(this::set)))
                .build();
    }

    @Override
    public String description() {
        return "Set the random-teleport zone for the running /rtp.";
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef who = ref(sender);
        double min = ctx.getArgument("minRange", Double.class);
        double max = ctx.getArgument("maxRange", Double.class);
        if (max < min) {
            services.notifier().send(who, TeleportMessageKey.SETTPR_INVALID);
            return 0;
        }
        RtpWorldSettings updated = services.rtpQueue().updateRadii(min, max);
        services.notifier()
                .send(
                        who,
                        TeleportMessageKey.SETTPR_SET,
                        Map.of(
                                "min", format(updated.minRadius()),
                                "max", format(updated.maxRadius())));
        return Command.SINGLE_SUCCESS;
    }

    private static String format(double value) {
        return Long.toString(Math.round(value));
    }
}
