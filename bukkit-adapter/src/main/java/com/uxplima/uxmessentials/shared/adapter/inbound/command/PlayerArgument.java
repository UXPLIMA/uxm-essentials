package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerArgument
        implements CustomArgumentType<PlayerSelectorArgumentResolver, PlayerSelectorArgumentResolver> {

    private static final PlayerArgument SINGLE = new PlayerArgument(true, null);
    private static final PlayerArgument MANY = new PlayerArgument(false, null);

    private static volatile @Nullable Bound bound;
    private static volatile Visibility visibility = Visibility.EVERYONE;

    private final boolean single;
    private final @Nullable ArgumentType<PlayerSelectorArgumentResolver> selectors;

    private PlayerArgument(boolean single, @Nullable ArgumentType<PlayerSelectorArgumentResolver> selectors) {
        this.single = single;
        this.selectors = selectors;
    }

    @FunctionalInterface
    public interface Visibility {

        Visibility EVERYONE = (source, target) -> true;

        boolean mayLocate(CommandSourceStack source, PlayerRef target);
    }

    static PlayerArgument withSelectors(ArgumentType<PlayerSelectorArgumentResolver> selectors) {
        return new PlayerArgument(true, Objects.requireNonNull(selectors, "selectors"));
    }

    public static PlayerArgument player() {
        return SINGLE;
    }

    public static PlayerArgument players() {
        return MANY;
    }

    public static RequiredArgumentBuilder<CommandSourceStack, PlayerSelectorArgumentResolver> single(String name) {
        return Commands.argument(name, player()).suggests(CommandSuggestions.singlePlayerTarget());
    }

    public static void bind(PlayerLookup lookup, NetworkPresence presence) {
        bound = new Bound(Objects.requireNonNull(lookup, "lookup"), Objects.requireNonNull(presence, "presence"));
    }

    public static void bindVisibility(Visibility rule) {
        visibility = Objects.requireNonNull(rule, "rule");
    }

    public static boolean mayLocate(CommandSourceStack source, PlayerRef target) {
        return visibility.mayLocate(Objects.requireNonNull(source, "source"), Objects.requireNonNull(target, "target"));
    }

    public static void unbind() {
        bound = null;
        visibility = Visibility.EVERYONE;
    }

    @Override
    public PlayerSelectorArgumentResolver parse(StringReader reader) throws CommandSyntaxException {
        if (reader.canRead() && reader.peek() == '@') {
            return getNativeType().parse(reader);
        }
        return new Named(token(reader));
    }

    @Override
    public <S> PlayerSelectorArgumentResolver parse(StringReader reader, S source) throws CommandSyntaxException {
        if (reader.canRead() && reader.peek() == '@') {
            return getNativeType().parse(reader, source);
        }
        return new Named(token(reader));
    }

    @Override
    public ArgumentType<PlayerSelectorArgumentResolver> getNativeType() {
        if (selectors != null) {
            return selectors;
        }
        return single ? ArgumentTypes.player() : ArgumentTypes.players();
    }

    public static MessageLine miss(CommandContext<CommandSourceStack> ctx, String argument, MessageKey unknown) {
        Objects.requireNonNull(unknown, "unknown");
        String typed = typed(ctx, argument);
        Map<String, String> args = Map.of("player", typed);
        Optional<String> name = name(ctx, argument);
        if (name.isEmpty()) {
            return new MessageLine(unknown, args);
        }
        NameMatch here = matchHere(name.get());
        if (here instanceof NameMatch.Ambiguous) {
            return here.miss(unknown, args);
        }
        Bound current = bound;
        if (current == null) {
            return new MessageLine(unknown, args);
        }
        Optional<OnlinePlayer> elsewhere = elsewhere(current, ctx.getSource(), name.get());
        if (elsewhere.isPresent()) {
            return new MessageLine(
                    SharedMessageKey.COMMAND_TARGET_ELSEWHERE,
                    Map.of(
                            "player", elsewhere.get().player().name(),
                            "server", elsewhere.get().server()));
        }
        return new MessageLine(unknown, args);
    }

    public static Optional<OnlinePlayer> elsewhere(CommandContext<CommandSourceStack> ctx, String argument) {
        Bound current = bound;
        Optional<String> name = name(ctx, argument);
        return current == null || name.isEmpty() ? Optional.empty() : elsewhere(current, ctx.getSource(), name.get());
    }

    public static Optional<OnlinePlayer> elsewhere(CommandSourceStack source, String name) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(name, "name");
        Bound current = bound;
        return current == null ? Optional.empty() : elsewhere(current, source, name);
    }

    public static Optional<String> name(CommandContext<CommandSourceStack> ctx, String argument) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(argument, "argument");
        try {
            return ctx.getArgument(argument, PlayerSelectorArgumentResolver.class) instanceof Named named
                    ? Optional.of(named.name())
                    : Optional.empty();
        } catch (IllegalArgumentException absent) {
            return Optional.empty();
        }
    }

    public static String typed(CommandContext<CommandSourceStack> ctx, String argument) {
        for (ParsedCommandNode<CommandSourceStack> node : ctx.getNodes()) {
            if (node.getNode().getName().equals(argument)) {
                return node.getRange().get(ctx.getInput());
            }
        }
        return name(ctx, argument).orElse("");
    }

    private static String token(StringReader reader) throws CommandSyntaxException {
        if (reader.canRead() && StringReader.isQuotedStringStart(reader.peek())) {
            return reader.readQuotedString();
        }
        int start = reader.getCursor();
        while (reader.canRead() && !Character.isWhitespace(reader.peek())) {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    private static NameMatch matchHere(String name) {
        Optional<UUID> id = uuid(name);
        if (id.isPresent()) {
            Player player = Bukkit.getPlayer(id.get());
            return player == null
                    ? NameMatch.unknown()
                    : NameMatch.found(new PlayerRef(player.getUniqueId(), player.getName()));
        }
        Bound current = bound;
        if (current != null) {
            return current.lookup().matchOnlineByName(name);
        }
        Player exact = Bukkit.getPlayerExact(name);
        return exact == null
                ? NameMatch.unknown()
                : NameMatch.found(new PlayerRef(exact.getUniqueId(), exact.getName()));
    }

    private static Optional<OnlinePlayer> elsewhere(Bound current, CommandSourceStack source, String name) {
        Optional<UUID> id = uuid(name);
        Optional<OnlinePlayer> online = id.isPresent()
                ? current.presence().find(id.get())
                : current.presence()
                        .matchByName(name)
                        .player()
                        .flatMap(ref -> current.presence().find(ref.uuid()));
        Visibility rule = visibility;
        return online.filter(found -> !found.server().equals(current.presence().localServer()))
                .filter(found -> rule.mayLocate(source, found.player()));
    }

    private static Optional<UUID> uuid(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException notUuid) {
            return Optional.empty();
        }
    }

    private record Bound(PlayerLookup lookup, NetworkPresence presence) {}

    private record Named(String name) implements PlayerSelectorArgumentResolver {

        @Override
        public List<Player> resolve(CommandSourceStack source) {
            Optional<PlayerRef> here = matchHere(name).player();
            if (here.isEmpty()) {
                return List.of();
            }
            Player player = Bukkit.getPlayer(here.get().uuid());
            return player == null ? List.of() : List.of(player);
        }
    }
}
