package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GamemodeCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.GAMEMODE_USE;

    private static final List<String> MODE_SUGGESTIONS = modeSuggestions();

    public GamemodeCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.GAMEMODE_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("gamemode")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("mode", Args.token())
                        .suggests(CommandSuggestions.fromStrings(() -> MODE_SUGGESTIONS))
                        .executes(this::setMode)
                        .then(PlayerTargets.players("player").executes(this::setMode)))
                .build();
    }

    @Override
    public String description() {
        return "Set game mode.";
    }

    private int setMode(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Optional<GameModeRef> mode = GameModeRef.parse(ctx.getArgument("mode", String.class));
        if (mode.isEmpty()) {
            feedback.send(sender, PlayerstateMessageKey.GAMEMODE_INVALID, Map.of());
            return 0;
        }
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        for (PlayerRef target : targets) {
            services.setGamemode().setFor(actor(ctx), target, mode.get());
        }
        return Command.SINGLE_SUCCESS;
    }

    private static List<String> modeSuggestions() {
        List<String> modes = new ArrayList<>();
        for (GameModeRef mode : GameModeRef.values()) {
            modes.add(mode.canonical());
            modes.add(mode.shortAlias());
            modes.add(Integer.toString(mode.id()));
        }
        return List.copyOf(modes);
    }
}
