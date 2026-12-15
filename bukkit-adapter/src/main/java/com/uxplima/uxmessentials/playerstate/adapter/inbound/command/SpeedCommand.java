package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.SpeedValue;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SpeedCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.SPEED_USE;

    public enum Target {
        BOTH("speed", "Set walk and fly speed."),
        WALK("walkspeed", "Set walk speed."),
        FLY("flyspeed", "Set fly speed.");

        private final String literal;
        private final String description;

        Target(String literal, String description) {
            this.literal = literal;
            this.description = description;
        }
    }

    private final Target target;

    public SpeedCommand(Target target, PlayerStateServices services, Messages messages) {
        super(services, messages);
        this.target = Objects.requireNonNull(target, "target");
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.SPEED_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(target.literal)
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0, SpeedValue.MAX_SCALE))
                        .executes(this::set)
                        .then(PlayerTargets.players("player").executes(this::set)))
                .build();
    }

    @Override
    public String description() {
        return target.description;
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        SpeedValue value = SpeedValue.of(ctx.getArgument("value", Double.class));
        for (PlayerRef target : targets) {
            apply(actor(ctx), target, value);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void apply(PlayerRef actor, PlayerRef subject, SpeedValue value) {
        switch (target) {
            case BOTH -> services.setSpeed().setBoth(actor, subject, value);
            case WALK -> services.setSpeed().setWalk(actor, subject, value);
            case FLY -> services.setSpeed().setFly(actor, subject, value);
        }
    }
}
