package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GamemodeAliasCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.GAMEMODE_USE;

    private final String literal;
    private final GameModeRef mode;

    public GamemodeAliasCommand(String literal, GameModeRef mode, PlayerStateServices services, Messages messages) {
        super(services, messages);
        this.literal = Objects.requireNonNull(literal, "literal");
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.GAMEMODE_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal)
                .requires(Gate.permission(PERMISSION))
                .executes(this::set)
                .then(PlayerTargets.players("player").executes(this::set))
                .build();
    }

    @Override
    public String description() {
        return "Set game mode to " + mode.canonical() + ".";
    }

    private int set(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        for (PlayerRef target : targets) {
            services.setGamemode().setFor(actor(ctx), target, mode);
        }
        return Command.SINGLE_SUCCESS;
    }
}
