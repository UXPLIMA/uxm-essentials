package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerTargets {

    private PlayerTargets() {}

    public static RequiredArgumentBuilder<CommandSourceStack, PlayerSelectorArgumentResolver> players(String name) {
        Objects.requireNonNull(name, "name");
        return Commands.argument(name, PlayerArgument.players()).suggests(CommandSuggestions.playerTargets());
    }

    public static List<Player> resolveAll(CommandContext<CommandSourceStack> ctx, String argName) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(argName, "argName");
        try {
            PlayerSelectorArgumentResolver resolver = ctx.getArgument(argName, PlayerSelectorArgumentResolver.class);
            return resolver.resolve(ctx.getSource());
        } catch (CommandSyntaxException unmatched) {
            return List.of();
        }
    }
}
