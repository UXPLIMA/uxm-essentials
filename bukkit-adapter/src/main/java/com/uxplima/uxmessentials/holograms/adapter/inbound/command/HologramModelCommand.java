package com.uxplima.uxmessentials.holograms.adapter.inbound.command;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.holograms.adapter.HologramServices;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramModelCommand extends HologramCommandSupport {

    private final PlayerLookup players;

    HologramModelCommand(
            HologramServices services,
            Messages messages,
            Supplier<? extends Collection<String>> hologramNames,
            PlayerLookup players) {
        super(services, messages, hologramNames);
        this.players = java.util.Objects.requireNonNull(players, "players");
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> nodes() {
        return List.of(
                contentNode("item", this::item),
                contentNode("block", this::block),
                contentNode("head", this::head),
                contentNode("entity", this::entity));
    }

    private int entity(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String raw = content(ctx).strip();
        org.bukkit.entity.EntityType type = parseEntityType(raw);
        if (type == null) {
            feedback.send(sender, HologramsMessageKey.HOLOGRAM_ENTITY_INVALID, Map.of("value", raw));
            return 0;
        }
        services.model().setEntity(actor(ctx), nameArg(ctx), type.name());
        return Command.SINGLE_SUCCESS;
    }

    private static org.bukkit.entity.@org.jspecify.annotations.Nullable EntityType parseEntityType(String raw) {
        org.bukkit.entity.EntityType type;
        try {
            type = org.bukkit.entity.EntityType.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
        Class<?> entityClass = type.getEntityClass();
        boolean living = entityClass != null && org.bukkit.entity.LivingEntity.class.isAssignableFrom(entityClass);
        return type.isSpawnable() && living ? type : null;
    }

    private LiteralArgumentBuilder<CommandSourceStack> contentNode(String literal, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .then(nameArgument("name")
                        .then(Commands.argument("content", StringArgumentType.greedyString())
                                .executes(action)));
    }

    private int item(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String raw = content(ctx);
        Material material = Material.matchMaterial(raw.strip().toUpperCase(Locale.ROOT));
        if (material == null || !material.isItem()) {
            feedback.send(sender, HologramsMessageKey.HOLOGRAM_ITEM_INVALID, Map.of("value", raw));
            return 0;
        }
        services.model().setItem(actor(ctx), nameArg(ctx), material.name());
        return Command.SINGLE_SUCCESS;
    }

    private int block(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String raw = content(ctx).strip();
        if (!isValidBlockData(raw)) {
            feedback.send(sender, HologramsMessageKey.HOLOGRAM_BLOCK_INVALID, Map.of("value", raw));
            return 0;
        }
        services.model().setBlock(actor(ctx), nameArg(ctx), raw);
        return Command.SINGLE_SUCCESS;
    }

    private int head(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String raw = content(ctx).strip();
        String texture = resolveTexture(raw, sender);
        if (texture == null) {
            feedback.send(sender, HologramsMessageKey.HOLOGRAM_HEAD_INVALID, Map.of("value", raw));
            return 0;
        }
        services.model().setHead(actor(ctx), nameArg(ctx), texture);
        return Command.SINGLE_SUCCESS;
    }

    private @org.jspecify.annotations.Nullable String resolveTexture(String raw, CommandSender sender) {
        if (raw.toLowerCase(Locale.ROOT).startsWith("texture:")) {
            String base64 = raw.substring("texture:".length()).strip();
            return base64.isBlank() ? null : base64;
        }
        Player target = raw.equalsIgnoreCase("self") && sender instanceof Player player
                ? player
                : OnlineByName.player(players, raw);
        return target == null ? null : textureOf(target);
    }

    private static @org.jspecify.annotations.Nullable String textureOf(Player player) {
        for (com.destroystokyo.paper.profile.ProfileProperty property :
                player.getPlayerProfile().getProperties()) {
            if (property.getName().equals("textures")) {
                return property.getValue();
            }
        }
        return null;
    }

    private static boolean isValidBlockData(String raw) {
        try {
            Bukkit.createBlockData(raw);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static HologramName nameArg(CommandContext<CommandSourceStack> ctx) {
        return HologramName.of(ctx.getArgument("name", String.class));
    }

    private static String content(CommandContext<CommandSourceStack> ctx) {
        return ctx.getArgument("content", String.class);
    }
}
