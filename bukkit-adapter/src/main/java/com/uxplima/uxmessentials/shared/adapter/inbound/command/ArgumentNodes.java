package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec.ArgType;
import com.uxplima.uxmlib.command.Args;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ArgumentNodes {

    private ArgumentNodes() {}

    public static ArgumentBuilder<CommandSourceStack, ?> chain(
            List<ArgumentSpec> args, Command<CommandSourceStack> executor) {
        Objects.requireNonNull(args, "args");
        Objects.requireNonNull(executor, "executor");
        if (args.isEmpty()) {
            throw new IllegalArgumentException("an argument chain needs at least one argument");
        }
        int last = args.size() - 1;
        RequiredArgumentBuilder<CommandSourceStack, ?> node = node(args.get(last), true);
        node.executes(executor);
        for (int i = last - 1; i >= 0; i--) {
            RequiredArgumentBuilder<CommandSourceStack, ?> outer = node(args.get(i), false);
            if (args.get(i + 1).optional()) {
                outer.executes(executor);
            }
            node = outer.then(node);
        }
        return node;
    }

    public sealed interface Reading {

        record Values(Map<String, String> values) implements Reading {
            public Values {
                values = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(values));
            }
        }

        record Unmatched(String argument) implements Reading {}
    }

    public static Reading read(CommandContext<CommandSourceStack> ctx, List<ArgumentSpec> args)
            throws CommandSyntaxException {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(args, "args");
        Map<String, String> values = new LinkedHashMap<>();
        for (ArgumentSpec arg : args) {
            if (!present(ctx, arg.name())) {
                values.put(arg.name(), "");
                continue;
            }
            if (arg.type() == ArgType.ONLINE_PLAYER) {
                Optional<String> player = resolvePlayerName(ctx, arg.name());
                if (player.isEmpty()) {
                    return new Reading.Unmatched(arg.name());
                }
                values.put(arg.name(), player.get());
                continue;
            }
            values.put(arg.name(), stringify(ctx, arg));
        }
        return new Reading.Values(values);
    }

    private static boolean present(CommandContext<CommandSourceStack> ctx, String name) {
        for (ParsedCommandNode<CommandSourceStack> parsed : ctx.getNodes()) {
            if (name.equals(parsed.getNode().getName())) {
                return true;
            }
        }
        return false;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> node(ArgumentSpec arg, boolean last) {
        RequiredArgumentBuilder<CommandSourceStack, ?> node = Commands.argument(arg.name(), argumentType(arg, last));
        suggestionsFor(arg.type()).ifPresent(node::suggests);
        return node;
    }

    private static ArgumentType<?> argumentType(ArgumentSpec arg, boolean last) {
        if (last && arg.greedy() && arg.type() == ArgType.STRING) {
            return StringArgumentType.greedyString();
        }
        return switch (arg.type()) {
            case INT ->
                arg.min().isEmpty() && arg.max().isEmpty()
                        ? IntegerArgumentType.integer()
                        : IntegerArgumentType.integer(
                                arg.min().map(Double::intValue).orElse(Integer.MIN_VALUE),
                                arg.max().map(Double::intValue).orElse(Integer.MAX_VALUE));
            case DOUBLE ->
                arg.min().isEmpty() && arg.max().isEmpty()
                        ? DoubleArgumentType.doubleArg()
                        : DoubleArgumentType.doubleArg(
                                arg.min().orElse(-Double.MAX_VALUE), arg.max().orElse(Double.MAX_VALUE));
            case BOOL -> BoolArgumentType.bool();
            case ONLINE_PLAYER -> PlayerArgument.player();
            case STRING, PLAYER, MATERIAL, WORLD -> Args.token();
        };
    }

    private static Optional<SuggestionProvider<CommandSourceStack>> suggestionsFor(ArgType type) {
        return switch (type) {
            case PLAYER -> Optional.of(CommandSuggestions.onlinePlayers());
            case MATERIAL -> Optional.of(materialSuggestions());
            case WORLD -> Optional.of(worldSuggestions());
            case ONLINE_PLAYER -> Optional.of(CommandSuggestions.singlePlayerTarget());
            case STRING, INT, DOUBLE, BOOL -> Optional.empty();
        };
    }

    private static SuggestionProvider<CommandSourceStack> materialSuggestions() {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (Material material : Material.values()) {
                String name = material.name().toLowerCase(Locale.ROOT);
                if (prefix.isEmpty() || name.startsWith(prefix)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };
    }

    private static SuggestionProvider<CommandSourceStack> worldSuggestions() {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (World world : Bukkit.getWorlds()) {
                String name = world.getName();
                if (prefix.isEmpty() || name.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };
    }

    private static String stringify(CommandContext<CommandSourceStack> ctx, ArgumentSpec arg)
            throws CommandSyntaxException {
        String name = arg.name();
        return switch (arg.type()) {
            case INT -> Integer.toString(IntegerArgumentType.getInteger(ctx, name));
            case DOUBLE -> Double.toString(DoubleArgumentType.getDouble(ctx, name));
            case BOOL -> Boolean.toString(BoolArgumentType.getBool(ctx, name));
            case STRING, PLAYER, MATERIAL, WORLD, ONLINE_PLAYER -> StringArgumentType.getString(ctx, name);
        };
    }

    private static Optional<String> resolvePlayerName(CommandContext<CommandSourceStack> ctx, String name) {
        try {
            PlayerSelectorArgumentResolver resolver = ctx.getArgument(name, PlayerSelectorArgumentResolver.class);
            List<Player> resolved = resolver.resolve(ctx.getSource());
            return resolved.isEmpty()
                    ? Optional.empty()
                    : Optional.of(resolved.get(0).getName());
        } catch (CommandSyntaxException unmatched) {
            return Optional.empty();
        }
    }
}
