package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.bukkit.DyeColor;
import org.bukkit.entity.Horse;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.outbound.NpcTypeData;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class NpcDataCommands extends NpcCommandSupport {

    private static final List<String> DATA_KEYS = List.of(
            "baby",
            "size",
            "charged",
            "villager_type",
            "villager_profession",
            "villager_level",
            "horse_color",
            "horse_markings",
            "horse_style",
            "llama_variant",
            "sheep_color",
            "wolf_collar",
            "shulker_color",
            "shulker_peek",
            "panda_gene",
            "parrot_variant",
            "axolotl_variant",
            "fox_type",
            "rabbit_type",
            "goat_screaming",
            "allay_dancing",
            "piglin_dancing",
            "camel_dash",
            "bee_nectar",
            "vex_charging",
            "axolotl_playing_dead",
            "illager_celebrating",
            "wolf_sitting",
            "cat_sitting",
            "panda_eating",
            "fox_pose",
            "sniffer_state",
            "armadillo_state",
            "use_item",
            "shaking",
            "sheep_sheared",
            "bee_rolling",
            "bee_stung",
            "tropical_fish",
            "armor_stand_small",
            "armor_stand_arms",
            "armor_stand_no_baseplate",
            "armor_stand_marker",
            "armor_stand_head",
            "armor_stand_body",
            "armor_stand_left_arm",
            "armor_stand_right_arm",
            "armor_stand_left_leg",
            "armor_stand_right_leg",
            "interaction_width",
            "interaction_height",
            "block",
            "item",
            "text",
            "display_scale",
            "display_billboard",
            "text_background",
            "text_line_width",
            "display_translation",
            "wolf_variant",
            "chicken_variant",
            "cow_variant",
            "pig_variant",
            "cat_variant",
            "frog_variant");
    private static final List<String> BOOLEAN_VALUES = List.of("true", "false");
    private static final List<String> CAT_VARIANT_VALUES = List.of(
            "tabby",
            "black",
            "red",
            "siamese",
            "british_shorthair",
            "calico",
            "persian",
            "ragdoll",
            "white",
            "jellie",
            "all_black");
    private static final List<String> FROG_VARIANT_VALUES = List.of("temperate", "warm", "cold");

    private static final List<String> FOX_POSE_VALUES = List.of("standing", "sitting", "sleeping", "crouching");

    private static final List<String> SNIFFER_STATE_VALUES =
            List.of("idling", "feeling_happy", "scenting", "sniffing", "searching", "digging", "rising");

    private static final List<String> ARMADILLO_STATE_VALUES = List.of("idle", "rolling", "scared", "unrolling");

    private static final List<String> USE_ITEM_VALUES = List.of("none", "main_hand", "off_hand");
    private static final List<String> WOLF_VARIANT_VALUES =
            List.of("pale", "spotted", "snowy", "black", "ashen", "rusty", "woods", "chestnut", "striped");
    private static final List<String> TEMPERATURE_VARIANT_VALUES = List.of("temperate", "warm", "cold");
    private static final List<String> HORSE_COLOR_VALUES = List.of("0", "1", "2", "3", "4", "5", "6");
    private static final List<String> HORSE_MARKINGS_VALUES = List.of("0", "1", "2", "3", "4");
    private static final List<String> HORSE_STYLE_VALUES = Arrays.stream(Horse.Style.values())
            .map(style -> style.name().toLowerCase(Locale.ROOT))
            .toList();
    private static final List<String> LLAMA_VARIANT_VALUES = List.of("0", "1", "2", "3");
    private static final List<String> SHEEP_COLOR_VALUES = Arrays.stream(DyeColor.values())
            .map(color -> color.name().toLowerCase(Locale.ROOT))
            .toList();
    private static final List<String> SHULKER_PEEK_VALUES = List.of("0", "25", "50", "75", "100");
    private static final List<String> PANDA_GENE_VALUES = List.of("0", "1", "2", "3", "4", "5", "6");
    private static final List<String> TROPICAL_FISH_VALUES = java.util.stream.IntStream.rangeClosed(0, 21)
            .mapToObj(Integer::toString)
            .toList();
    private static final List<String> ARMOR_STAND_POSE_VALUES = List.of("0,0,0");
    private static final List<String> INTERACTION_SIZE_VALUES = List.of("1.0", "2.0");
    private static final List<String> BLOCK_VALUES = List.of("stone", "oak_log", "glass");
    private static final List<String> ITEM_VALUES = List.of("diamond", "golden_apple", "diamond_sword");
    private static final List<String> DISPLAY_SCALE_VALUES = List.of("1.0", "2.0", "0.5", "2,1,2");
    private static final List<String> DISPLAY_TRANSLATION_VALUES = List.of("0,0,0", "0,0.5,0");
    private static final List<String> BILLBOARD_VALUES = List.of("fixed", "vertical", "horizontal", "center");
    private static final List<String> BACKGROUND_VALUES = List.of("#80000000", "#FF1E1E1E", "#00000000");
    private static final List<String> LINE_WIDTH_VALUES = List.of("200", "100", "400");

    NpcDataCommands(
            NpcServices services,
            java.util.function.Supplier<? extends java.util.Collection<String>> npcNames,
            Messages messages) {
        super(services, npcNames, messages);
    }

    LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("data")
                .then(Commands.literal("set")
                        .then(nameArgument()
                                .then(Commands.argument("key", Args.token())
                                        .suggests(this::suggestDataKeys)
                                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                                .suggests(this::suggestDataValues)
                                                .executes(this::dataSet)))))
                .then(Commands.literal("clear")
                        .then(nameArgument()
                                .then(Commands.argument("key", Args.token())
                                        .suggests(this::suggestDataKeys)
                                        .executes(this::dataClear))))
                .then(Commands.literal("list").then(nameArgument().executes(this::dataList)));
    }

    private int dataSet(CommandContext<CommandSourceStack> ctx) {
        org.bukkit.command.CommandSender sender = Sender.audience(ctx.getSource());
        String key = ctx.getArgument("key", String.class).toLowerCase(Locale.ROOT);
        String value = value(ctx);
        if (!NpcTypeData.isKnownKey(key) || !NpcTypeData.isValidValue(key, value)) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_DATA, Map.of("key", key, "value", value));
            return 0;
        }
        services.setData().set(actor(ctx), nameArg(ctx), key, value);
        return Command.SINGLE_SUCCESS;
    }

    private int dataClear(CommandContext<CommandSourceStack> ctx) {
        org.bukkit.command.CommandSender sender = Sender.audience(ctx.getSource());
        String key = ctx.getArgument("key", String.class).toLowerCase(Locale.ROOT);
        if (!NpcTypeData.isKnownKey(key)) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_DATA, Map.of("key", key, "value", ""));
            return 0;
        }
        services.setData().set(actor(ctx), nameArg(ctx), key, null);
        return Command.SINGLE_SUCCESS;
    }

    private int dataList(CommandContext<CommandSourceStack> ctx) {
        services.listData().list(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Suggestions> suggestDataKeys(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return suggest(builder, DATA_KEYS);
    }

    private CompletableFuture<Suggestions> suggestDataValues(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String key = ctx.getArgument("key", String.class).toLowerCase(Locale.ROOT);
        return switch (key) {
            case "baby",
                    "charged",
                    "goat_screaming",
                    "allay_dancing",
                    "piglin_dancing",
                    "camel_dash",
                    "bee_nectar",
                    "vex_charging",
                    "axolotl_playing_dead",
                    "illager_celebrating",
                    "wolf_sitting",
                    "cat_sitting",
                    "panda_eating",
                    "shaking",
                    "sheep_sheared",
                    "bee_rolling",
                    "bee_stung",
                    "armor_stand_small",
                    "armor_stand_arms",
                    "armor_stand_no_baseplate",
                    "armor_stand_marker" -> suggest(builder, BOOLEAN_VALUES);
            case "fox_pose" -> suggest(builder, FOX_POSE_VALUES);
            case "sniffer_state" -> suggest(builder, SNIFFER_STATE_VALUES);
            case "armadillo_state" -> suggest(builder, ARMADILLO_STATE_VALUES);
            case "use_item" -> suggest(builder, USE_ITEM_VALUES);
            case "cat_variant" -> suggest(builder, CAT_VARIANT_VALUES);
            case "frog_variant" -> suggest(builder, FROG_VARIANT_VALUES);
            case "wolf_variant" -> suggest(builder, WOLF_VARIANT_VALUES);
            case "chicken_variant", "cow_variant", "pig_variant" -> suggest(builder, TEMPERATURE_VARIANT_VALUES);
            case "horse_color" -> suggest(builder, HORSE_COLOR_VALUES);
            case "horse_markings" -> suggest(builder, HORSE_MARKINGS_VALUES);
            case "horse_style" -> suggest(builder, HORSE_STYLE_VALUES);
            case "llama_variant" -> suggest(builder, LLAMA_VARIANT_VALUES);
            case "sheep_color", "wolf_collar", "shulker_color" -> suggest(builder, SHEEP_COLOR_VALUES);
            case "shulker_peek" -> suggest(builder, SHULKER_PEEK_VALUES);
            case "panda_gene" -> suggest(builder, PANDA_GENE_VALUES);
            case "tropical_fish" -> suggest(builder, TROPICAL_FISH_VALUES);
            case "armor_stand_head",
                    "armor_stand_body",
                    "armor_stand_left_arm",
                    "armor_stand_right_arm",
                    "armor_stand_left_leg",
                    "armor_stand_right_leg" -> suggest(builder, ARMOR_STAND_POSE_VALUES);
            case "interaction_width", "interaction_height" -> suggest(builder, INTERACTION_SIZE_VALUES);
            case "block" -> suggest(builder, BLOCK_VALUES);
            case "item" -> suggest(builder, ITEM_VALUES);
            case "display_scale" -> suggest(builder, DISPLAY_SCALE_VALUES);
            case "display_translation" -> suggest(builder, DISPLAY_TRANSLATION_VALUES);
            case "display_billboard" -> suggest(builder, BILLBOARD_VALUES);
            case "text_background" -> suggest(builder, BACKGROUND_VALUES);
            case "text_line_width" -> suggest(builder, LINE_WIDTH_VALUES);
            default -> builder.buildFuture();
        };
    }
}
