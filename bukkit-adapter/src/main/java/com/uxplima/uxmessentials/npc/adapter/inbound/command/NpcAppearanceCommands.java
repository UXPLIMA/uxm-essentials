package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.outbound.EquipmentPayloads;
import com.uxplima.uxmessentials.npc.domain.EquipmentSlot;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.packet.npc.NpcPose;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class NpcAppearanceCommands extends NpcCommandSupport {

    private static final String HAND_KEYWORD = "hand";
    private static final double MIN_SCALE = 0.0625;
    private static final double MAX_SCALE = 16.0;
    private static final String INVALID_MATERIAL = "invalid-material";

    private static final List<String> SLOT_WORDS = List.of("mainhand", "offhand", "head", "chest", "legs", "feet");
    private static final List<String> MATERIAL_KEYWORDS = List.of("hand", "air", "none");
    private static final List<String> COLOR_WORDS = List.of(
            "black",
            "dark_blue",
            "dark_green",
            "dark_aqua",
            "dark_red",
            "dark_purple",
            "gold",
            "gray",
            "dark_gray",
            "blue",
            "green",
            "aqua",
            "red",
            "light_purple",
            "yellow",
            "white");

    NpcAppearanceCommands(
            NpcServices services,
            java.util.function.Supplier<? extends java.util.Collection<String>> npcNames,
            Messages messages) {
        super(services, npcNames, messages);
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> nodes() {
        return List.of(typeNode(), equipNode(), glowNode(), poseNode(), scaleNode());
    }

    private LiteralArgumentBuilder<CommandSourceStack> typeNode() {
        return Commands.literal("type")
                .then(nameArgument()
                        .then(Commands.argument("type", Args.token())
                                .suggests(this::suggestEntityTypes)
                                .executes(this::type)));
    }

    private int type(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String word = ctx.getArgument("type", String.class);
        EntityType entityType = parseRenderableType(word);
        if (entityType == null) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_ENTITY_TYPE, Map.of("type", word));
            return 0;
        }
        services.type().setEntityType(actor(ctx), nameArg(ctx), entityType.name());
        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Suggestions> suggestEntityTypes(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (EntityType type : EntityType.values()) {
            if (isRenderableType(type) && type.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                builder.suggest(type.name());
            }
        }
        return builder.buildFuture();
    }

    private CompletableFuture<Suggestions> suggestMaterials(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String keyword : MATERIAL_KEYWORDS) {
            if (keyword.startsWith(prefix)) {
                builder.suggest(keyword);
            }
        }
        for (Material material : Material.values()) {
            if (material.isItem() && material.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                builder.suggest(material.name().toLowerCase(Locale.ROOT));
            }
        }
        return builder.buildFuture();
    }

    private LiteralArgumentBuilder<CommandSourceStack> equipNode() {
        return Commands.literal("equip")
                .then(nameArgument()
                        .then(Commands.literal("clear").executes(this::equipClear))
                        .then(Commands.literal("list").executes(this::equipList))
                        .then(Commands.argument("slot", Args.token())
                                .suggests((ctx, builder) -> suggest(builder, SLOT_WORDS))
                                .then(Commands.argument("material", Args.token())
                                        .suggests(this::suggestMaterials)
                                        .executes(this::equip))));
    }

    private int equipClear(CommandContext<CommandSourceStack> ctx) {
        services.equip().clearAll(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private int equipList(CommandContext<CommandSourceStack> ctx) {
        services.listEquip().list(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private int equip(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Optional<EquipmentSlot> slot = EquipmentSlot.parse(ctx.getArgument("slot", String.class));
        if (slot.isEmpty()) {
            feedback.send(
                    sender, NpcMessageKey.NPC_INVALID_SLOT, Map.of("slot", ctx.getArgument("slot", String.class)));
            return 0;
        }
        String material = resolveMaterial(sender, ctx.getArgument("material", String.class));
        if (INVALID_MATERIAL.equals(material)) {
            return 0;
        }
        services.equip().setEquipment(actor(ctx), nameArg(ctx), slot.get(), material);
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> glowNode() {
        return Commands.literal("glow")
                .then(nameArgument()
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .suggests((ctx, builder) -> suggest(builder, BOOLEAN_WORDS))
                                .executes(this::glow)
                                .then(Commands.argument("color", Args.token())
                                        .suggests((ctx, builder) -> suggest(builder, COLOR_WORDS))
                                        .executes(this::glow))));
    }

    private int glow(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        boolean glowing = ctx.getArgument("value", Boolean.class);
        String color = colorArg(ctx);
        if (glowing && color != null && !isKnownColor(color)) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_COLOR, Map.of("color", color));
            return 0;
        }
        services.glow().setGlowing(actor(ctx), nameArg(ctx), glowing, color == null ? "" : color);
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> poseNode() {
        return Commands.literal("pose")
                .then(nameArgument()
                        .then(Commands.argument("pose", Args.token())
                                .suggests(this::suggestPoses)
                                .executes(this::pose)));
    }

    private int pose(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String word = ctx.getArgument("pose", String.class);
        NpcPose pose = parsePose(word);
        if (pose == null) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_POSE, Map.of("pose", word));
            return 0;
        }
        services.pose().setPose(actor(ctx), nameArg(ctx), pose.name());
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> scaleNode() {
        return Commands.literal("scale")
                .then(nameArgument()
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                .executes(this::scale)));
    }

    private int scale(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        double value = ctx.getArgument("value", Double.class);
        if (!Double.isFinite(value) || value < MIN_SCALE || value > MAX_SCALE) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_SCALE, Map.of("scale", Double.toString(value)));
            return 0;
        }
        services.scale().setScale(actor(ctx), nameArg(ctx), value);
        return Command.SINGLE_SUCCESS;
    }

    private static @Nullable NpcPose parsePose(String word) {
        try {
            return NpcPose.valueOf(word.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    private CompletableFuture<Suggestions> suggestPoses(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (NpcPose pose : NpcPose.values()) {
            if (pose.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                builder.suggest(pose.name());
            }
        }
        return builder.buildFuture();
    }

    private String resolveMaterial(CommandSender sender, String word) {
        String normalized = word.strip().toLowerCase(Locale.ROOT);
        if (normalized.equals("air") || normalized.equals("none")) {
            return "";
        }
        if (normalized.equals(HAND_KEYWORD)) {
            if (!(sender instanceof Player player)) {
                feedback.send(sender, NpcMessageKey.NPC_PLAYERS_ONLY, Map.of());
                return INVALID_MATERIAL;
            }
            return handToken(player);
        }
        Material material = Material.matchMaterial(word.strip());
        if (material == null || !material.isItem()) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_MATERIAL, Map.of("material", word));
            return INVALID_MATERIAL;
        }
        return material.name();
    }

    private static String handToken(Player sender) {
        ItemStack hand = sender.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            return "";
        }
        ItemStack one = hand.clone();
        one.setAmount(1);
        return EquipmentPayloads.serialize(one);
    }

    private static boolean isKnownColor(String word) {
        try {
            com.uxplima.uxmlib.packet.npc.NamedColor.valueOf(word.strip().toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException unknown) {
            return false;
        }
    }

    private static @Nullable String colorArg(CommandContext<CommandSourceStack> ctx) {
        try {
            return ctx.getArgument("color", String.class);
        } catch (IllegalArgumentException absent) {
            return null;
        }
    }
}
