package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.domain.GlowColor;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GlowCommand extends PlayerstateCommandSupport implements CommandRegistration {

    private static final String PERMISSION = PlayerstatePermissions.GLOW_USE;
    private static final String COLOUR_PERMISSION = PlayerstatePermissions.GLOW_COLOR;

    private static final List<String> COLOUR_IDS =
            Arrays.stream(GlowColor.values()).map(GlowColor::id).toList();

    public GlowCommand(PlayerStateServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    String othersNode() {
        return PlayerstatePermissions.GLOW_OTHERS;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("glow")
                .requires(Gate.permission(PERMISSION))
                .executes(this::toggle)
                .then(Commands.argument("color", Args.token())
                        .suggests(CommandSuggestions.fromStrings(() -> COLOUR_IDS))
                        .executes(this::colour)
                        .then(PlayerTargets.players("player").executes(this::colour)))
                .build();
    }

    @Override
    public String description() {
        return "Toggle a glowing outline, in a colour of your choice.";
    }

    private int toggle(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        services.toggleGlow().toggle(ref(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int colour(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String typed = StringArgumentType.getString(ctx, "color");
        Optional<GlowColor> colour = GlowColor.fromId(typed);
        if (colour.isEmpty()) {
            feedback.send(sender, PlayerstateMessageKey.GLOW_COLOR_INVALID, Map.of("color", typed));
            return 0;
        }
        if (!sender.hasPermission(COLOUR_PERMISSION)) {
            feedback.send(sender, SharedMessageKey.COMMAND_NO_PERMISSION, Map.of());
            return 0;
        }
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        if (targets.isEmpty()) {
            return 0;
        }
        for (PlayerRef target : targets) {
            services.toggleGlow().colourFor(actor(ctx), target, colour.get());
        }
        return Command.SINGLE_SUCCESS;
    }
}
