package com.uxplima.uxmessentials.kits.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.uxplima.uxmessentials.kits.adapter.KitServices;
import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class KitCommandSupport {

    static final MessageKey PLAYERS_ONLY = SharedMessageKey.COMMAND_PLAYERS_ONLY;

    static final MessageKey UNKNOWN_PLAYER = SharedMessageKey.COMMAND_UNKNOWN_PLAYER;

    final KitServices services;
    final CommandFeedback feedback;

    KitCommandSupport(KitServices services, Messages messages) {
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

    final void unknownPlayer(CommandSender sender, String name) {
        feedback.send(sender, UNKNOWN_PLAYER, Map.of("player", name));
    }

    final Optional<PlayerRef> resolveSelectorTarget(CommandContext<CommandSourceStack> ctx, CommandSender sender) {
        try {
            PlayerSelectorArgumentResolver resolver = ctx.getArgument("player", PlayerSelectorArgumentResolver.class);
            List<Player> resolved = resolver.resolve(ctx.getSource());
            if (resolved.isEmpty()) {
                feedback.send(sender, PlayerArgument.miss(ctx, "player", UNKNOWN_PLAYER));
                return Optional.empty();
            }
            return Optional.of(ref(resolved.get(0)));
        } catch (CommandSyntaxException unmatched) {
            unknownPlayer(sender, typedTarget(ctx));
            return Optional.empty();
        }
    }

    static RequiredArgumentBuilder<CommandSourceStack, PlayerSelectorArgumentResolver> playerSelectorArgument(
            String argName) {
        return Commands.argument(argName, PlayerArgument.player()).suggests(CommandSuggestions.singlePlayerTarget());
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    static List<KitItem> inventoryItems(Player player) {
        return KitItemCodec.encodeAll(player.getInventory().getContents());
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> kitNameArgument(String argName) {
        return Commands.argument(argName, Args.token()).suggests(CommandSuggestions.forPlayer(this::claimableKitIds));
    }

    private List<String> claimableKitIds(PlayerRef viewer) {
        return services.listKits().available(viewer).stream()
                .map(kit -> kit.id().value())
                .toList();
    }

    private static String typedTarget(CommandContext<CommandSourceStack> ctx) {
        return ctx.getNodes().stream()
                .filter(node -> "player".equals(node.getNode().getName()))
                .findFirst()
                .map(node -> node.getRange().get(ctx.getInput()))
                .orElse("");
    }
}
