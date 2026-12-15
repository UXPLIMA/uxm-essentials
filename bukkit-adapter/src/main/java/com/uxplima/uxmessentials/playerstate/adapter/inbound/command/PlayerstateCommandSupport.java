package com.uxplima.uxmessentials.playerstate.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class PlayerstateCommandSupport {

    static final String OTHERS_PERMISSION = PlayerstatePermissions.PLAYERSTATE_OTHERS;

    private static final MessageKey PLAYERS_ONLY = SharedMessageKey.COMMAND_PLAYERS_ONLY;
    private static final MessageKey UNKNOWN_PLAYER = SharedMessageKey.COMMAND_UNKNOWN_PLAYER;
    private static final MessageKey NO_PERMISSION = SharedMessageKey.COMMAND_NO_PERMISSION;

    final PlayerStateServices services;
    final Messages messages;
    final CommandFeedback feedback;

    PlayerstateCommandSupport(PlayerStateServices services, Messages messages) {
        this.services = Objects.requireNonNull(services, "services");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = new CommandFeedback(messages);
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        reply(sender, PLAYERS_ONLY, Map.of());
        return null;
    }

    final List<PlayerRef> resolveTargets(CommandContext<CommandSourceStack> ctx, CommandSender sender) {
        Optional<PlayerSelectorArgumentResolver> resolver = selector(ctx);
        if (resolver.isEmpty()) {
            if (sender instanceof Player player) {
                return List.of(BukkitRefs.toRef(player));
            }
            reply(sender, PLAYERS_ONLY, Map.of());
            return List.of();
        }
        if (!mayTargetOthers(sender)) {
            reply(sender, NO_PERMISSION, Map.of());
            return List.of();
        }
        return resolveSelector(resolver.get(), ctx, sender);
    }

    String othersNode() {
        return OTHERS_PERMISSION;
    }

    final boolean mayTargetOthers(CommandSender sender) {
        return sender.hasPermission(OTHERS_PERMISSION) || sender.hasPermission(othersNode());
    }

    final Optional<PlayerRef> resolveTarget(CommandContext<CommandSourceStack> ctx, CommandSender sender) {
        List<PlayerRef> targets = resolveTargets(ctx, sender);
        return targets.isEmpty() ? Optional.empty() : Optional.of(targets.get(0));
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    final Optional<PlayerRef> resolveNamedTarget(CommandContext<CommandSourceStack> ctx, CommandSender sender) {
        String typed = typedPlayerArg(ctx);
        if (typed.isEmpty()) {
            if (sender instanceof Player player) {
                return Optional.of(BukkitRefs.toRef(player));
            }
            reply(sender, PLAYERS_ONLY, Map.of());
            return Optional.empty();
        }
        if (!mayTargetOthers(sender)) {
            reply(sender, NO_PERMISSION, Map.of());
            return Optional.empty();
        }
        NameMatch match = services.players().matchOnlineByName(typed);
        if (match.player().isEmpty()) {
            MessageLine miss = match.miss(UNKNOWN_PLAYER, Map.of("player", typed));
            if (match instanceof NameMatch.Unknown) {
                miss = services.targets().elsewhere(ctx.getSource(), typed).orElse(miss);
            }
            feedback.send(sender, miss);
        }
        return match.player();
    }

    final void resolveStoredTarget(
            CommandContext<CommandSourceStack> ctx, CommandSender sender, Consumer<PlayerRef> then) {
        String typed = typedPlayerArg(ctx);
        if (typed.isEmpty()) {
            if (sender instanceof Player player) {
                PlayerRef self = BukkitRefs.toRef(player);
                services.targets().async(() -> then.accept(self));
            } else {
                reply(sender, PLAYERS_ONLY, Map.of());
            }
            return;
        }
        if (!mayTargetOthers(sender)) {
            reply(sender, NO_PERMISSION, Map.of());
            return;
        }
        services.targets().resolve(sender, typed, UNKNOWN_PLAYER, then);
    }

    final void resolveStorageTarget(
            CommandContext<CommandSourceStack> ctx, CommandSender sender, Consumer<PlayerRef> here) {
        String typed = typedPlayerArg(ctx);
        if (typed.isEmpty()) {
            if (sender instanceof Player player) {
                here.accept(BukkitRefs.toRef(player));
            } else {
                reply(sender, PLAYERS_ONLY, Map.of());
            }
            return;
        }
        if (!mayTargetOthers(sender)) {
            reply(sender, NO_PERMISSION, Map.of());
            return;
        }
        services.targets().resolveHere(ctx.getSource(), typed, UNKNOWN_PLAYER, here);
    }

    static SuggestionProvider<CommandSourceStack> onlinePlayerSuggestions() {
        return (ctx, builder) -> {
            String prefix = builder.getRemainingLowerCase();
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    builder.suggest(online.getName());
                }
            }
            return builder.buildFuture();
        };
    }

    private static String typedPlayerArg(CommandContext<CommandSourceStack> ctx) {
        try {
            return StringArgumentType.getString(ctx, "player");
        } catch (IllegalArgumentException absent) {
            return "";
        }
    }

    private List<PlayerRef> resolveSelector(
            PlayerSelectorArgumentResolver resolver, CommandContext<CommandSourceStack> ctx, CommandSender sender) {
        try {
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                feedback.send(sender, PlayerArgument.miss(ctx, "player", UNKNOWN_PLAYER));
                return List.of();
            }
            return resolved.stream().map(BukkitRefs::toRef).toList();
        } catch (CommandSyntaxException unmatched) {
            feedback.send(sender, PlayerArgument.miss(ctx, "player", UNKNOWN_PLAYER));
            return List.of();
        }
    }

    private Optional<PlayerSelectorArgumentResolver> selector(CommandContext<CommandSourceStack> ctx) {
        try {
            return Optional.of(ctx.getArgument("player", PlayerSelectorArgumentResolver.class));
        } catch (IllegalArgumentException absent) {
            return Optional.empty();
        }
    }

    private void reply(CommandSender sender, MessageKey key, Map<String, String> placeholders) {
        feedback.send(sender, key, placeholders);
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return CommandFeedback.refOf(Sender.audience(ctx.getSource()));
    }
}
