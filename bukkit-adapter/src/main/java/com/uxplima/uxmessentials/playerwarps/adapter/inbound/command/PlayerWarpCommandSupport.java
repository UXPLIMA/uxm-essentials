package com.uxplima.uxmessentials.playerwarps.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.playerwarps.adapter.PlayerWarpServices;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class PlayerWarpCommandSupport {

    static final MessageKey PLAYERS_ONLY = SharedMessageKey.COMMAND_PLAYERS_ONLY;

    static final MessageKey UNKNOWN_PLAYER = SharedMessageKey.COMMAND_UNKNOWN_PLAYER;

    final PlayerWarpServices services;
    final CommandFeedback feedback;

    PlayerWarpCommandSupport(PlayerWarpServices services, Messages messages) {
        this.services = Objects.requireNonNull(services, "services");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        feedback.send(sender, PLAYERS_ONLY, Map.of());
        return null;
    }

    final int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        feedback.usage(Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return CommandFeedback.refOf(Sender.audience(ctx.getSource()));
    }

    final void unknownPlayer(CommandSender sender, String name, NameMatch match) {
        feedback.send(sender, match.miss(UNKNOWN_PLAYER, Map.of("player", name)));
    }

    final void onPlayer(PlayerRef viewer, Runnable feedback) {
        services.scheduler().onEntity(viewer, feedback);
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    static Position position(Player player) {
        return BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
    }

    final @Nullable Target target(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return null;
        }
        PlayerWarpName name = warpName(sender, ctx.getArgument("name", String.class));
        if (name == null) {
            return null;
        }
        return new Target(sender, ref(sender), name);
    }

    final @Nullable PlayerWarpName warpName(CommandSender sender, String raw) {
        try {
            return PlayerWarpName.of(raw);
        } catch (IllegalArgumentException invalid) {
            feedback.send(sender, PlayerwarpsMessageKey.PWARP_INVALID_NAME, Map.of("value", raw));
            return null;
        }
    }

    static Optional<String> optionalText(String raw) {
        String trimmed = raw.strip();
        return trimmed.isEmpty() || trimmed.equals("-") ? Optional.empty() : Optional.of(trimmed);
    }

    static String argOr(CommandContext<CommandSourceStack> ctx, String name) {
        try {
            return ctx.getArgument(name, String.class);
        } catch (IllegalArgumentException absent) {
            return "";
        }
    }

    final int dispatch(CommandContext<CommandSourceStack> ctx, BiConsumer<PlayerRef, PlayerWarpName> action) {
        Target target = target(ctx);
        if (target == null) {
            return Command.SINGLE_SUCCESS;
        }
        services.scheduler().async(() -> action.accept(target.who(), target.name()));
        return Command.SINGLE_SUCCESS;
    }

    final void withPlayer(Target target, String playerName, Consumer<PlayerRef> action) {
        NameMatch match = services.players().matchByName(playerName);
        Optional<PlayerRef> resolved = match.player();
        if (resolved.isEmpty()) {
            onPlayer(target.who(), () -> unknownPlayer(target.sender(), playerName, match));
            return;
        }
        action.accept(resolved.get());
    }

    static LiteralArgumentBuilder<CommandSourceStack> verb(String literal, String permission) {
        return Commands.literal(literal).requires(Gate.permission(permission));
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> nameArg() {
        return Commands.argument("name", Args.token()).suggests(CommandSuggestions.forPlayer(services::ownWarpNames));
    }

    record Target(Player sender, PlayerRef who, PlayerWarpName name) {}
}
