package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CommandSuggestions {

    private static volatile VisibleNetwork network = VisibleNetwork.NONE;

    private CommandSuggestions() {}

    public static void network(VisibleNetwork players) {
        network = Objects.requireNonNull(players, "players");
    }

    public static List<String> visibleNetworkNames(@Nullable CommandSender sender) {
        Set<String> names = new LinkedHashSet<>();
        for (Player online : visibleOnlinePlayers(sender)) {
            names.add(online.getName());
        }
        names.addAll(network.namesElsewhere(sender));
        return List.copyOf(names);
    }

    public static List<Player> visibleOnlinePlayers(@Nullable CommandSender sender) {
        Player viewer = sender instanceof Player player ? player : null;
        List<Player> visible = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (viewer == null || viewer.canSee(online)) {
                visible.add(online);
            }
        }
        return visible;
    }

    public static SuggestionProvider<CommandSourceStack> onlinePlayers() {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (String name : visibleNetworkNames(Sender.audience(ctx.getSource()))) {
                if (matches(name, prefix)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };
    }

    public static SuggestionProvider<CommandSourceStack> loadedWorlds() {
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                if (matches(world.getName(), prefix)) {
                    builder.suggest(world.getName());
                }
            }
            return builder.buildFuture();
        };
    }

    private static final List<String> MULTI_PLAYER_SELECTORS = List.of("@a", "@p", "@r", "@s");

    private static final List<String> SINGLE_PLAYER_SELECTORS = List.of("@p", "@r", "@s");

    static List<String> playerSelectorTokens(boolean multi, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> source = multi ? MULTI_PLAYER_SELECTORS : SINGLE_PLAYER_SELECTORS;
        List<String> out = new ArrayList<>();
        for (String selector : source) {
            if (matches(selector, prefix)) {
                out.add(selector);
            }
        }
        return out;
    }

    public static SuggestionProvider<CommandSourceStack> playerTargets() {
        return (ctx, builder) -> selectorSuggestions(ctx, builder, true);
    }

    public static SuggestionProvider<CommandSourceStack> singlePlayerTarget() {
        return (ctx, builder) -> selectorSuggestions(ctx, builder, false);
    }

    private static CompletableFuture<Suggestions> selectorSuggestions(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder, boolean multi) {
        for (String token : playerSelectorTokens(multi, builder.getRemaining())) {
            builder.suggest(token);
        }
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Player online : visibleOnlinePlayers(Sender.audience(ctx.getSource()))) {
            String name = online.getName();
            if (matches(name, prefix)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }

    public static SuggestionProvider<CommandSourceStack> fromStrings(Supplier<? extends Collection<String>> values) {
        Objects.requireNonNull(values, "values");
        return (ctx, builder) -> {
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            Collection<String> current = values.get();
            if (current != null) {
                for (String value : current) {
                    if (value != null && matches(value, prefix)) {
                        builder.suggest(value);
                    }
                }
            }
            return builder.buildFuture();
        };
    }

    public static SuggestionProvider<CommandSourceStack> forPlayer(
            Function<PlayerRef, ? extends Collection<String>> lookup) {
        Objects.requireNonNull(lookup, "lookup");
        return (ctx, builder) -> {
            CommandSender sender = Sender.audience(ctx.getSource());
            if (!(sender instanceof Player player)) {
                return builder.buildFuture();
            }
            String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
            Collection<String> names = lookup.apply(BukkitRefs.toRef(player));
            if (names != null) {
                for (String name : names) {
                    if (name != null && matches(name, prefix)) {
                        builder.suggest(name);
                    }
                }
            }
            return builder.buildFuture();
        };
    }

    private static boolean matches(String candidate, String lowerPrefix) {
        return lowerPrefix.isEmpty() || candidate.toLowerCase(Locale.ROOT).startsWith(lowerPrefix);
    }

    public static RequiredArgumentBuilder<CommandSourceStack, String> playerArgument(String name) {
        Objects.requireNonNull(name, "name");
        return Commands.argument(name, Args.token()).suggests(onlinePlayers());
    }
}
