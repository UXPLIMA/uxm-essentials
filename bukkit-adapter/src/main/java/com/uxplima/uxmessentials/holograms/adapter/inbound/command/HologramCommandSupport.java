package com.uxplima.uxmessentials.holograms.adapter.inbound.command;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.uxplima.uxmessentials.holograms.adapter.HologramServices;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class HologramCommandSupport {

    final HologramServices services;
    final Messages messages;
    final CommandFeedback feedback;

    private final Supplier<? extends Collection<String>> hologramNames;

    HologramCommandSupport(
            HologramServices services, Messages messages, Supplier<? extends Collection<String>> hologramNames) {
        this.services = Objects.requireNonNull(services, "services");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.hologramNames = Objects.requireNonNull(hologramNames, "hologramNames");
        this.feedback = new CommandFeedback(messages);
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> nameArgument(String literal) {
        return Commands.argument(literal, StringArgumentType.string()).suggests(nameSuggestions());
    }

    final int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        feedback.usage(Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return CommandFeedback.refOf(Sender.audience(ctx.getSource()));
    }

    final SuggestionProvider<CommandSourceStack> nameSuggestions() {
        return CommandSuggestions.fromStrings(hologramNames);
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> choiceArgument(String literal, List<String> choices) {
        return Commands.argument(literal, Args.token()).suggests(CommandSuggestions.fromStrings(() -> choices));
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        feedback.send(sender, HologramsMessageKey.HOLOGRAM_PLAYERS_ONLY, Map.of());
        return null;
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    static Position position(Player player) {
        return BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
    }
}
