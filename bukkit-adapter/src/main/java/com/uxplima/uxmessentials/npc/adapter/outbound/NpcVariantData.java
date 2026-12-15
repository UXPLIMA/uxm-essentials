package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.shared.adapter.outbound.miniplaceholders.MiniPlaceholdersSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.packet.npc.ArmorStandPart;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class NpcVariantData {

    static final String KEY_HORSE_COLOR = "horse_color";
    static final String KEY_HORSE_MARKINGS = "horse_markings";
    static final String KEY_HORSE_STYLE = "horse_style";
    static final String KEY_LLAMA_VARIANT = "llama_variant";
    static final String KEY_SHEEP_COLOR = "sheep_color";
    static final String KEY_WOLF_COLLAR = "wolf_collar";
    static final String KEY_SHULKER_COLOR = "shulker_color";
    static final String KEY_SHULKER_PEEK = "shulker_peek";
    static final String KEY_PANDA_GENE = "panda_gene";
    static final String KEY_PARROT_VARIANT = "parrot_variant";
    static final String KEY_AXOLOTL_VARIANT = "axolotl_variant";
    static final String KEY_FOX_TYPE = "fox_type";
    static final String KEY_RABBIT_TYPE = "rabbit_type";
    static final String KEY_GOAT_SCREAMING = "goat_screaming";
    static final String KEY_ALLAY_DANCING = "allay_dancing";
    static final String KEY_PIGLIN_DANCING = "piglin_dancing";
    static final String KEY_CAMEL_DASH = "camel_dash";
    static final String KEY_BEE_NECTAR = "bee_nectar";
    static final String KEY_VEX_CHARGING = "vex_charging";
    static final String KEY_TROPICAL_FISH = "tropical_fish";
    static final String KEY_AS_SMALL = "armor_stand_small";
    static final String KEY_AS_ARMS = "armor_stand_arms";
    static final String KEY_AS_NO_BASEPLATE = "armor_stand_no_baseplate";
    static final String KEY_AS_MARKER = "armor_stand_marker";
    static final String KEY_AS_HEAD = "armor_stand_head";
    static final String KEY_AS_BODY = "armor_stand_body";
    static final String KEY_AS_LEFT_ARM = "armor_stand_left_arm";
    static final String KEY_AS_RIGHT_ARM = "armor_stand_right_arm";
    static final String KEY_AS_LEFT_LEG = "armor_stand_left_leg";
    static final String KEY_AS_RIGHT_LEG = "armor_stand_right_leg";
    static final String KEY_INTERACTION_WIDTH = "interaction_width";
    static final String KEY_INTERACTION_HEIGHT = "interaction_height";
    static final String KEY_BLOCK = "block";
    static final String KEY_ITEM = "item";
    static final String KEY_TEXT = "text";
    static final String KEY_DISPLAY_SCALE = "display_scale";
    static final String KEY_DISPLAY_BILLBOARD = "display_billboard";
    static final String KEY_TEXT_BACKGROUND = "text_background";
    static final String KEY_TEXT_LINE_WIDTH = "text_line_width";
    static final String KEY_DISPLAY_TRANSLATION = "display_translation";
    static final String KEY_AXOLOTL_PLAYING_DEAD = "axolotl_playing_dead";
    static final String KEY_ILLAGER_CELEBRATING = "illager_celebrating";
    static final String KEY_WOLF_SITTING = "wolf_sitting";
    static final String KEY_CAT_SITTING = "cat_sitting";
    static final String KEY_PANDA_EATING = "panda_eating";
    static final String KEY_FOX_POSE = "fox_pose";
    static final String KEY_SNIFFER_STATE = "sniffer_state";
    static final String KEY_ARMADILLO_STATE = "armadillo_state";
    static final String KEY_USE_ITEM = "use_item";
    static final String KEY_SHAKING = "shaking";
    static final String KEY_SHEEP_SHEARED = "sheep_sheared";
    static final String KEY_BEE_ROLLING = "bee_rolling";
    static final String KEY_BEE_STUNG = "bee_stung";

    private static final Set<EntityType> RAIDER_TYPES = Set.of(
            EntityType.PILLAGER,
            EntityType.VINDICATOR,
            EntityType.EVOKER,
            EntityType.ILLUSIONER,
            EntityType.RAVAGER,
            EntityType.WITCH);

    private static final int MAX_HORSE_COLOR = 6;

    private static final int MAX_HORSE_MARKINGS = 4;
    private static final int MAX_DYE_COLOR = 15;
    private static final int RABBIT_KILLER = 99;
    private static final float DEFAULT_INTERACTION_SIZE = 1.0f;
    private static final int MAX_SHULKER_PEEK = 100;
    private static final int MAX_PANDA_GENE = 6;
    private static final int MAX_TROPICAL_FISH_VARIANT = 21;

    private static final List<IntVariant> INT_VARIANTS = List.of(
            new IntVariant(KEY_LLAMA_VARIANT, EntityType.LLAMA, 3, NpcPackets::llamaVariant),
            new IntVariant(KEY_PARROT_VARIANT, EntityType.PARROT, 4, NpcPackets::parrotVariant),
            new IntVariant(KEY_AXOLOTL_VARIANT, EntityType.AXOLOTL, 4, NpcPackets::axolotlVariant),
            new IntVariant(KEY_FOX_TYPE, EntityType.FOX, 1, NpcPackets::foxType),
            new IntVariant(KEY_SHULKER_PEEK, EntityType.SHULKER, MAX_SHULKER_PEEK, NpcPackets::shulkerPeek),
            new IntVariant(KEY_PANDA_GENE, EntityType.PANDA, MAX_PANDA_GENE, NpcPackets::pandaGene),
            new IntVariant(
                    KEY_TROPICAL_FISH,
                    EntityType.TROPICAL_FISH,
                    MAX_TROPICAL_FISH_VARIANT,
                    NpcPackets::tropicalFishVariant));

    private static final List<ColorVariant> COLOR_VARIANTS = List.of(
            new ColorVariant(KEY_WOLF_COLLAR, EntityType.WOLF, NpcPackets::wolfCollar),
            new ColorVariant(KEY_SHULKER_COLOR, EntityType.SHULKER, NpcPackets::shulkerColor));

    private static final List<PoseVariant> ARMOR_STAND_POSES = List.of(
            new PoseVariant(KEY_AS_HEAD, ArmorStandPart.HEAD),
            new PoseVariant(KEY_AS_BODY, ArmorStandPart.BODY),
            new PoseVariant(KEY_AS_LEFT_ARM, ArmorStandPart.LEFT_ARM),
            new PoseVariant(KEY_AS_RIGHT_ARM, ArmorStandPart.RIGHT_ARM),
            new PoseVariant(KEY_AS_LEFT_LEG, ArmorStandPart.LEFT_LEG),
            new PoseVariant(KEY_AS_RIGHT_LEG, ArmorStandPart.RIGHT_LEG));

    private static final List<BoolVariant> BOOL_VARIANTS = List.of(
            new BoolVariant(KEY_GOAT_SCREAMING, EntityType.GOAT, NpcPackets::goatScreaming),
            new BoolVariant(KEY_ALLAY_DANCING, EntityType.ALLAY, NpcPackets::allayDancing),
            new BoolVariant(KEY_PIGLIN_DANCING, EntityType.PIGLIN, NpcPackets::piglinDancing),
            new BoolVariant(KEY_CAMEL_DASH, EntityType.CAMEL, NpcPackets::camelDash),
            new BoolVariant(KEY_VEX_CHARGING, EntityType.VEX, NpcPackets::vexCharging),
            new BoolVariant(KEY_AXOLOTL_PLAYING_DEAD, EntityType.AXOLOTL, NpcPackets::axolotlPlayingDead),
            new BoolVariant(KEY_WOLF_SITTING, EntityType.WOLF, NpcPackets::tameableSitting),
            new BoolVariant(KEY_CAT_SITTING, EntityType.CAT, NpcPackets::tameableSitting),
            new BoolVariant(KEY_PANDA_EATING, EntityType.PANDA, NpcPackets::pandaEating));

    private static final Set<String> FOX_POSE_VALUES = Set.of("standing", "sitting", "sleeping", "crouching");

    private static final Set<String> SNIFFER_STATES =
            Set.of("idling", "feeling_happy", "scenting", "sniffing", "searching", "digging", "rising");

    private static final Set<String> ARMADILLO_STATES = Set.of("idle", "rolling", "scared", "unrolling");

    private static final Set<String> USE_ITEM_VALUES = Set.of("none", "main_hand", "off_hand");

    private static final int FREEZE_SHIVER_TICKS = 200;

    private NpcVariantData() {}

    static void apply(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        applyHorse(packets, viewer, id, type, data, npc, log);
        for (ColorVariant variant : COLOR_VARIANTS) {
            applyColorVariant(packets, viewer, id, type, data, npc, log, variant);
        }
        applySheep(packets, viewer, id, type, data, npc, log);
        applyBee(packets, viewer, id, type, data, npc, log);
        applyRabbit(packets, viewer, id, type, data, npc, log);
        for (IntVariant variant : INT_VARIANTS) {
            applyIntVariant(packets, viewer, id, type, data, npc, log, variant);
        }
        for (BoolVariant variant : BOOL_VARIANTS) {
            applyBoolVariant(packets, viewer, id, type, data, npc, log, variant);
        }
        applyArmorStand(packets, viewer, id, type, data, npc, log);
        for (PoseVariant pose : ARMOR_STAND_POSES) {
            applyArmorStandPose(packets, viewer, id, type, data, npc, log, pose);
        }
        applyInteraction(packets, viewer, id, type, data, npc, log);
        applyCelebrating(packets, viewer, id, type, data, npc, log);
        applyFoxPose(packets, viewer, id, type, data, npc, log);
        applyEnumState(
                packets,
                viewer,
                id,
                type,
                data,
                npc,
                log,
                KEY_SNIFFER_STATE,
                EntityType.SNIFFER,
                SNIFFER_STATES,
                NpcPackets::snifferState);
        applyEnumState(
                packets,
                viewer,
                id,
                type,
                data,
                npc,
                log,
                KEY_ARMADILLO_STATE,
                EntityType.ARMADILLO,
                ARMADILLO_STATES,
                NpcPackets::armadilloState);
        applyUseItem(packets, viewer, id, type, data, npc, log);
        applyShaking(packets, viewer, id, type, data, npc, log);
        applyBlockDisplay(packets, viewer, id, type, data, npc, log);
        applyItemDisplay(packets, viewer, id, type, data, npc, log);
        applyTextDisplay(packets, viewer, id, type, data, npc, log);
        applyDisplayScale(packets, viewer, id, type, data, npc, log);
        applyDisplayTranslation(packets, viewer, id, type, data, npc, log);
        applyDisplayBillboard(packets, viewer, id, type, data, npc, log);
        applyTextBackground(packets, viewer, id, type, data, npc, log);
        applyTextLineWidth(packets, viewer, id, type, data, npc, log);
        NpcNameVariantData.apply(packets, viewer, id, type, data, npc, log);
    }

    private static void applyHorse(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        if (!data.containsKey(KEY_HORSE_COLOR)
                && !data.containsKey(KEY_HORSE_MARKINGS)
                && !data.containsKey(KEY_HORSE_STYLE)) {
            return;
        }
        if (type != EntityType.HORSE) {
            skip(log, npc, KEY_HORSE_COLOR, type, "type is not a horse");
            return;
        }
        int color = clampInt(data.get(KEY_HORSE_COLOR), MAX_HORSE_COLOR);
        int markings = resolveMarkings(data);
        packets.send(viewer, packets.horseVariant(id, color, markings));
    }

    private static void applyColorVariant(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            ColorVariant variant) {
        String value = data.get(variant.key());
        if (value == null) {
            return;
        }
        if (type != variant.type()) {
            skip(
                    log,
                    npc,
                    variant.key(),
                    type,
                    "type is not a " + variant.type().name().toLowerCase(Locale.ROOT));
            return;
        }
        Integer color = parseColorId(value);
        if (color == null) {
            skip(log, npc, variant.key(), type, "value is not a dye colour or 0-15 id: " + value);
            return;
        }
        variant.send().accept(packets, viewer, id, color);
    }

    private static void applyRabbit(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_RABBIT_TYPE);
        if (value == null) {
            return;
        }
        if (type != EntityType.RABBIT) {
            skip(log, npc, KEY_RABBIT_TYPE, type, "type is not a rabbit");
            return;
        }
        Integer parsed = parseInt(value);
        if (parsed == null || !isRabbitType(parsed)) {
            skip(log, npc, KEY_RABBIT_TYPE, type, "value is not a 0-5 coat or 99 (killer): " + value);
            return;
        }
        packets.send(viewer, packets.rabbitType(id, parsed));
    }

    private static void applyIntVariant(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            IntVariant variant) {
        String value = data.get(variant.key());
        if (value == null) {
            return;
        }
        if (type != variant.type()) {
            skip(
                    log,
                    npc,
                    variant.key(),
                    type,
                    "type is not a " + variant.type().name().toLowerCase(Locale.ROOT));
            return;
        }
        Integer parsed = parseInt(value);
        if (parsed == null || parsed < 0 || parsed > variant.max()) {
            skip(log, npc, variant.key(), type, "value is out of range 0-" + variant.max() + ": " + value);
            return;
        }
        variant.send().accept(packets, viewer, id, parsed);
    }

    private static void applyBoolVariant(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            BoolVariant variant) {
        String value = data.get(variant.key());
        if (value == null) {
            return;
        }
        if (type != variant.type()) {
            skip(
                    log,
                    npc,
                    variant.key(),
                    type,
                    "type is not a " + variant.type().name().toLowerCase(Locale.ROOT));
            return;
        }
        Boolean parsed = parseBool(value);
        if (parsed == null) {
            skip(log, npc, variant.key(), type, "value is not true or false: " + value);
            return;
        }
        variant.send().accept(packets, viewer, id, parsed);
    }

    private static void applyArmorStand(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        if (!data.containsKey(KEY_AS_SMALL)
                && !data.containsKey(KEY_AS_ARMS)
                && !data.containsKey(KEY_AS_NO_BASEPLATE)
                && !data.containsKey(KEY_AS_MARKER)) {
            return;
        }
        if (type != EntityType.ARMOR_STAND) {
            skip(log, npc, KEY_AS_SMALL, type, "type is not an armor stand");
            return;
        }
        packets.send(
                viewer,
                packets.armorStandFlags(
                        id,
                        boolFlag(data, KEY_AS_SMALL),
                        boolFlag(data, KEY_AS_ARMS),
                        boolFlag(data, KEY_AS_NO_BASEPLATE),
                        boolFlag(data, KEY_AS_MARKER)));
    }

    private static boolean boolFlag(Map<String, String> data, String key) {
        String value = data.get(key);
        return value != null && Boolean.TRUE.equals(parseBool(value));
    }

    private static void applyArmorStandPose(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            PoseVariant pose) {
        String value = data.get(pose.key());
        if (value == null) {
            return;
        }
        if (type != EntityType.ARMOR_STAND) {
            skip(log, npc, pose.key(), type, "type is not an armor stand");
            return;
        }
        float[] angles = parseAngles(value);
        if (angles == null) {
            skip(log, npc, pose.key(), type, "value is not three comma-separated angles: " + value);
            return;
        }
        packets.send(viewer, packets.armorStandPose(id, pose.part(), angles[0], angles[1], angles[2]));
    }

    private static void applyInteraction(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        if (!data.containsKey(KEY_INTERACTION_WIDTH) && !data.containsKey(KEY_INTERACTION_HEIGHT)) {
            return;
        }
        if (type != EntityType.INTERACTION) {
            skip(log, npc, KEY_INTERACTION_WIDTH, type, "type is not an interaction entity");
            return;
        }
        float width = dimension(data.get(KEY_INTERACTION_WIDTH));
        float height = dimension(data.get(KEY_INTERACTION_HEIGHT));
        packets.send(viewer, packets.interactionSize(id, width, height));
    }

    private static void applyBlockDisplay(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_BLOCK);
        if (value == null) {
            return;
        }
        if (type != EntityType.BLOCK_DISPLAY) {
            skip(log, npc, KEY_BLOCK, type, "type is not a block display");
            return;
        }
        BlockData block = parseBlockData(value);
        if (block == null) {
            skip(log, npc, KEY_BLOCK, type, "value is not valid block data: " + value);
            return;
        }
        packets.send(viewer, packets.blockDisplayState(id, block));
    }

    private static void applyItemDisplay(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_ITEM);
        if (value == null) {
            return;
        }
        if (type != EntityType.ITEM_DISPLAY) {
            skip(log, npc, KEY_ITEM, type, "type is not an item display");
            return;
        }
        ItemStack item = EquipmentPayloads.resolve(value).orElse(null);
        if (item == null) {
            skip(log, npc, KEY_ITEM, type, "value is not a material or item token: " + value);
            return;
        }
        packets.send(viewer, packets.itemDisplayItem(id, item));
    }

    private static void applyCelebrating(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_ILLAGER_CELEBRATING);
        if (value == null) {
            return;
        }
        if (!RAIDER_TYPES.contains(type)) {
            skip(log, npc, KEY_ILLAGER_CELEBRATING, type, "type is not a raider");
            return;
        }
        Boolean celebrating = parseBool(value);
        if (celebrating == null) {
            skip(log, npc, KEY_ILLAGER_CELEBRATING, type, "value is not true or false: " + value);
            return;
        }
        packets.send(viewer, packets.raiderCelebrating(id, celebrating));
    }

    private static void applySheep(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String colorValue = data.get(KEY_SHEEP_COLOR);
        String shearedValue = data.get(KEY_SHEEP_SHEARED);
        if (colorValue == null && shearedValue == null) {
            return;
        }
        if (type != EntityType.SHEEP) {
            skip(log, npc, colorValue != null ? KEY_SHEEP_COLOR : KEY_SHEEP_SHEARED, type, "type is not a sheep");
            return;
        }
        int color = 0;
        if (colorValue != null) {
            Integer parsed = parseColorId(colorValue);
            if (parsed == null) {
                skip(log, npc, KEY_SHEEP_COLOR, type, "value is not a dye colour or 0 to 15 id: " + colorValue);
                return;
            }
            color = parsed;
        }
        boolean sheared = false;
        if (shearedValue != null) {
            Boolean parsed = parseBool(shearedValue);
            if (parsed == null) {
                skip(log, npc, KEY_SHEEP_SHEARED, type, "value is not true or false: " + shearedValue);
                return;
            }
            sheared = parsed;
        }
        packets.send(viewer, packets.sheepWool(id, color, sheared));
    }

    private static void applyBee(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String nectarValue = data.get(KEY_BEE_NECTAR);
        String rollingValue = data.get(KEY_BEE_ROLLING);
        String stungValue = data.get(KEY_BEE_STUNG);
        if (nectarValue == null && rollingValue == null && stungValue == null) {
            return;
        }
        if (type != EntityType.BEE) {
            skip(log, npc, KEY_BEE_NECTAR, type, "type is not a bee");
            return;
        }
        Boolean nectar = parseBeeFlag(nectarValue, KEY_BEE_NECTAR, type, npc, log);
        Boolean rolling = parseBeeFlag(rollingValue, KEY_BEE_ROLLING, type, npc, log);
        Boolean stung = parseBeeFlag(stungValue, KEY_BEE_STUNG, type, npc, log);
        if (nectar == null || rolling == null || stung == null) {
            return;
        }
        packets.send(viewer, packets.beeFlags(id, nectar, rolling, stung));
    }

    private static @Nullable Boolean parseBeeFlag(
            @Nullable String value, String key, EntityType type, Npc npc, Logger log) {
        if (value == null) {
            return Boolean.FALSE;
        }
        Boolean parsed = parseBool(value);
        if (parsed == null) {
            skip(log, npc, key, type, "value is not true or false: " + value);
        }
        return parsed;
    }

    private static void applyFoxPose(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_FOX_POSE);
        if (value == null) {
            return;
        }
        if (type != EntityType.FOX) {
            skip(log, npc, KEY_FOX_POSE, type, "type is not a fox");
            return;
        }
        String pose = value.toLowerCase(Locale.ROOT);
        if (!FOX_POSE_VALUES.contains(pose)) {
            skip(log, npc, KEY_FOX_POSE, type, "value is not a known fox pose: " + value);
            return;
        }
        packets.send(
                viewer,
                packets.foxFlags(id, pose.equals("sitting"), pose.equals("sleeping"), pose.equals("crouching")));
    }

    private static void applyEnumState(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            String key,
            EntityType expected,
            Set<String> values,
            EnumStateSender sender) {
        String value = data.get(key);
        if (value == null) {
            return;
        }
        if (type != expected) {
            skip(log, npc, key, type, "type does not support this state");
            return;
        }
        String state = value.toLowerCase(Locale.ROOT);
        if (!values.contains(state)) {
            skip(log, npc, key, type, "value is not a known state: " + value);
            return;
        }
        Object packet = sender.build(packets, id, state);
        if (packet == null) {
            skip(log, npc, key, type, "server does not know this state: " + value);
            return;
        }
        packets.send(viewer, packet);
    }

    private static void applyUseItem(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_USE_ITEM);
        if (value == null) {
            return;
        }
        if (!isLiving(type)) {
            skip(log, npc, KEY_USE_ITEM, type, "type is not a living entity");
            return;
        }
        String hand = value.toLowerCase(Locale.ROOT);
        if (!USE_ITEM_VALUES.contains(hand)) {
            skip(log, npc, KEY_USE_ITEM, type, "value is not none/main_hand/off_hand: " + value);
            return;
        }
        packets.send(viewer, packets.usingItem(id, !hand.equals("none"), hand.equals("off_hand")));
    }

    private static void applyShaking(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_SHAKING);
        if (value == null) {
            return;
        }
        if (!isLiving(type)) {
            skip(log, npc, KEY_SHAKING, type, "type is not a living entity");
            return;
        }
        Boolean shaking = parseBool(value);
        if (shaking == null) {
            skip(log, npc, KEY_SHAKING, type, "value is not true or false: " + value);
            return;
        }
        packets.send(viewer, packets.frozenTicks(id, shaking ? FREEZE_SHIVER_TICKS : 0));
    }

    private static boolean isVisualDisplay(EntityType type) {
        return type == EntityType.BLOCK_DISPLAY || type == EntityType.ITEM_DISPLAY || type == EntityType.TEXT_DISPLAY;
    }

    private static boolean isLiving(EntityType type) {
        Class<?> entityClass = type.getEntityClass();
        return entityClass != null && LivingEntity.class.isAssignableFrom(entityClass);
    }

    private static void applyDisplayScale(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_DISPLAY_SCALE);
        if (value == null) {
            return;
        }
        if (!isVisualDisplay(type)) {
            skip(log, npc, KEY_DISPLAY_SCALE, type, "type is not a block/item/text display");
            return;
        }
        if (value.indexOf(',') >= 0) {
            float[] axes = parseAngles(value);
            if (axes == null || axes[0] <= 0 || axes[1] <= 0 || axes[2] <= 0) {
                skip(log, npc, KEY_DISPLAY_SCALE, type, "value is not a positive x,y,z scale: " + value);
                return;
            }
            packets.send(viewer, packets.displayScale(id, axes[0], axes[1], axes[2]));
            return;
        }
        Float scale = parseFloat(value);
        if (scale == null || !Float.isFinite(scale) || scale <= 0) {
            skip(log, npc, KEY_DISPLAY_SCALE, type, "value is not a positive scale: " + value);
            return;
        }
        packets.send(viewer, packets.displayScale(id, scale));
    }

    private static void applyDisplayTranslation(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_DISPLAY_TRANSLATION);
        if (value == null) {
            return;
        }
        if (!isVisualDisplay(type)) {
            skip(log, npc, KEY_DISPLAY_TRANSLATION, type, "type is not a block/item/text display");
            return;
        }
        float[] offset = parseAngles(value);
        if (offset == null) {
            skip(log, npc, KEY_DISPLAY_TRANSLATION, type, "value is not three comma-separated offsets: " + value);
            return;
        }
        packets.send(viewer, packets.displayTranslation(id, offset[0], offset[1], offset[2]));
    }

    private static void applyDisplayBillboard(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_DISPLAY_BILLBOARD);
        if (value == null) {
            return;
        }
        if (!isVisualDisplay(type)) {
            skip(log, npc, KEY_DISPLAY_BILLBOARD, type, "type is not a block/item/text display");
            return;
        }
        Byte constraint = parseBillboard(value);
        if (constraint == null) {
            skip(log, npc, KEY_DISPLAY_BILLBOARD, type, "value is not a billboard mode: " + value);
            return;
        }
        packets.send(viewer, packets.displayBillboard(id, constraint));
    }

    private static void applyTextBackground(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_TEXT_BACKGROUND);
        if (value == null) {
            return;
        }
        if (type != EntityType.TEXT_DISPLAY) {
            skip(log, npc, KEY_TEXT_BACKGROUND, type, "type is not a text display");
            return;
        }
        Integer argb = parseArgb(value);
        if (argb == null) {
            skip(log, npc, KEY_TEXT_BACKGROUND, type, "value is not a hex ARGB colour: " + value);
            return;
        }
        packets.send(viewer, packets.textDisplayBackground(id, argb));
    }

    private static void applyTextLineWidth(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_TEXT_LINE_WIDTH);
        if (value == null) {
            return;
        }
        if (type != EntityType.TEXT_DISPLAY) {
            skip(log, npc, KEY_TEXT_LINE_WIDTH, type, "type is not a text display");
            return;
        }
        Integer width = parseInt(value);
        if (width == null || width <= 0) {
            skip(log, npc, KEY_TEXT_LINE_WIDTH, type, "value is not a positive line width: " + value);
            return;
        }
        packets.send(viewer, packets.textDisplayLineWidth(id, width));
    }

    private static @Nullable Byte parseBillboard(String value) {
        return switch (value.strip().toUpperCase(Locale.ROOT)) {
            case "FIXED" -> (byte) 0;
            case "VERTICAL" -> (byte) 1;
            case "HORIZONTAL" -> (byte) 2;
            case "CENTER" -> (byte) 3;
            default -> null;
        };
    }

    private static @Nullable Integer parseArgb(String value) {
        String hex = value.strip();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }
        if (hex.length() != 6 && hex.length() != 8) {
            return null;
        }
        try {
            long bits = Long.parseLong(hex, 16);
            return hex.length() == 6 ? (0xFF000000 | (int) bits) : (int) bits;
        } catch (NumberFormatException notHex) {
            return null;
        }
    }

    private static void applyTextDisplay(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_TEXT);
        if (value == null) {
            return;
        }
        if (type != EntityType.TEXT_DISPLAY) {
            skip(log, npc, KEY_TEXT, type, "type is not a text display");
            return;
        }
        try {
            String resolved =
                    PlaceholderApiSupport.markupBridge(viewer.getUniqueId()).apply(value);
            packets.send(
                    viewer,
                    packets.textDisplayText(
                            id,
                            MiniMessage.miniMessage().deserialize(resolved, MiniPlaceholdersSupport.globalResolver())));
        } catch (RuntimeException badMiniMessage) {
            skip(log, npc, KEY_TEXT, type, "value is not valid MiniMessage: " + badMiniMessage);
        }
    }

    private static @Nullable BlockData parseBlockData(String value) {
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Bukkit.createBlockData(trimmed.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static float dimension(@Nullable String value) {
        Float parsed = value == null ? null : parseFloat(value);
        return parsed == null || !Float.isFinite(parsed) || parsed < 0 ? DEFAULT_INTERACTION_SIZE : parsed;
    }

    private static boolean isDimension(String value) {
        Float parsed = parseFloat(value);
        return parsed != null && Float.isFinite(parsed) && parsed >= 0;
    }

    private static float @Nullable [] parseAngles(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length != 3) {
            return null;
        }
        float[] angles = new float[3];
        for (int i = 0; i < 3; i++) {
            Float angle = parseFloat(parts[i]);
            if (angle == null || !Float.isFinite(angle)) {
                return null;
            }
            angles[i] = angle;
        }
        return angles;
    }

    private static @Nullable Float parseFloat(String value) {
        try {
            return Float.valueOf(value.strip());
        } catch (NumberFormatException notAFloat) {
            return null;
        }
    }

    static boolean isKnownKey(String key) {
        return KEYS.contains(key.toLowerCase(Locale.ROOT)) || NpcNameVariantData.isKnownKey(key);
    }

    static boolean isValidValue(String key, String value) {
        String lower = key.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case KEY_HORSE_COLOR -> isInRange(value, MAX_HORSE_COLOR);
            case KEY_HORSE_MARKINGS -> isInRange(value, MAX_HORSE_MARKINGS);
            case KEY_HORSE_STYLE -> parseStyle(value) != null;
            case KEY_SHEEP_COLOR, KEY_WOLF_COLLAR, KEY_SHULKER_COLOR -> parseColorId(value) != null;
            case KEY_GOAT_SCREAMING,
                    KEY_ALLAY_DANCING,
                    KEY_PIGLIN_DANCING,
                    KEY_CAMEL_DASH,
                    KEY_BEE_NECTAR,
                    KEY_VEX_CHARGING,
                    KEY_AXOLOTL_PLAYING_DEAD,
                    KEY_ILLAGER_CELEBRATING,
                    KEY_WOLF_SITTING,
                    KEY_CAT_SITTING,
                    KEY_PANDA_EATING,
                    KEY_SHEEP_SHEARED,
                    KEY_BEE_ROLLING,
                    KEY_BEE_STUNG,
                    KEY_AS_SMALL,
                    KEY_AS_ARMS,
                    KEY_AS_NO_BASEPLATE,
                    KEY_AS_MARKER -> parseBool(value) != null;
            case KEY_FOX_POSE -> FOX_POSE_VALUES.contains(value.toLowerCase(Locale.ROOT));
            case KEY_SNIFFER_STATE -> SNIFFER_STATES.contains(value.toLowerCase(Locale.ROOT));
            case KEY_ARMADILLO_STATE -> ARMADILLO_STATES.contains(value.toLowerCase(Locale.ROOT));
            case KEY_USE_ITEM -> USE_ITEM_VALUES.contains(value.toLowerCase(Locale.ROOT));
            case KEY_SHAKING -> parseBool(value) != null;
            case KEY_AS_HEAD, KEY_AS_BODY, KEY_AS_LEFT_ARM, KEY_AS_RIGHT_ARM, KEY_AS_LEFT_LEG, KEY_AS_RIGHT_LEG ->
                parseAngles(value) != null;
            case KEY_INTERACTION_WIDTH, KEY_INTERACTION_HEIGHT -> isDimension(value);
            case KEY_BLOCK, KEY_ITEM, KEY_TEXT -> !value.isBlank();
            case KEY_DISPLAY_SCALE -> {
                if (value.indexOf(',') >= 0) {
                    float[] axes = parseAngles(value);
                    yield axes != null && axes[0] > 0 && axes[1] > 0 && axes[2] > 0;
                }
                Float scale = parseFloat(value);
                yield scale != null && Float.isFinite(scale) && scale > 0;
            }
            case KEY_DISPLAY_TRANSLATION -> parseAngles(value) != null;
            case KEY_DISPLAY_BILLBOARD -> parseBillboard(value) != null;
            case KEY_TEXT_BACKGROUND -> parseArgb(value) != null;
            case KEY_TEXT_LINE_WIDTH -> {
                Integer width = parseInt(value);
                yield width != null && width > 0;
            }
            case KEY_RABBIT_TYPE -> {
                Integer parsed = parseInt(value);
                yield parsed != null && isRabbitType(parsed);
            }
            default -> {
                if (NpcNameVariantData.isKnownKey(lower)) {
                    yield NpcNameVariantData.isValidValue(lower, value);
                }
                IntVariant variant = byKey(lower);
                yield variant != null && isInRange(value, variant.max());
            }
        };
    }

    private static boolean isInRange(String value, int max) {
        Integer parsed = parseInt(value);
        return parsed != null && parsed >= 0 && parsed <= max;
    }

    private static boolean isRabbitType(int value) {
        return (value >= 0 && value <= 5) || value == RABBIT_KILLER;
    }

    private static int clampInt(@Nullable String value, int max) {
        Integer parsed = parseInt(value);
        return parsed == null ? 0 : Math.clamp(parsed, 0, max);
    }

    private static int resolveMarkings(Map<String, String> data) {
        Integer style = parseStyle(data.get(KEY_HORSE_STYLE));
        return style != null ? style : clampInt(data.get(KEY_HORSE_MARKINGS), MAX_HORSE_MARKINGS);
    }

    private static @Nullable Integer parseStyle(@Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return markingsOf(Horse.Style.valueOf(value.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException notAStyle) {
            return null;
        }
    }

    private static int markingsOf(Horse.Style style) {
        return switch (style) {
            case NONE -> 0;
            case WHITE -> 1;
            case WHITEFIELD -> 2;
            case WHITE_DOTS -> 3;
            case BLACK_DOTS -> 4;
        };
    }

    private static @Nullable Integer parseColorId(String value) {
        String trimmed = value.strip();
        Integer raw = parseInt(trimmed);
        if (raw != null) {
            return raw >= 0 && raw <= MAX_DYE_COLOR ? raw : null;
        }
        try {
            return (int) DyeColor.valueOf(trimmed.toUpperCase(Locale.ROOT)).getWoolData();
        } catch (IllegalArgumentException notADyeColor) {
            return null;
        }
    }

    private static @Nullable Boolean parseBool(String value) {
        String trimmed = value.strip().toLowerCase(Locale.ROOT);
        return switch (trimmed) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            default -> null;
        };
    }

    private static @Nullable Integer parseInt(@Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.strip());
        } catch (NumberFormatException notAnInt) {
            return null;
        }
    }

    private static @Nullable IntVariant byKey(String key) {
        for (IntVariant variant : INT_VARIANTS) {
            if (variant.key().equals(key)) {
                return variant;
            }
        }
        return null;
    }

    private static void skip(Logger log, Npc npc, String key, EntityType type, String reason) {
        log.debug("NPC {} skips variant-data {} on a {} NPC ({})", npc.name().value(), key, type.name(), reason);
    }

    private record IntVariant(String key, EntityType type, int max, IntVariantSender send) {}

    private record ColorVariant(String key, EntityType type, IntVariantSender send) {}

    private record BoolVariant(String key, EntityType type, BoolVariantSender send) {}

    private record PoseVariant(String key, ArmorStandPart part) {}

    @FunctionalInterface
    private interface BoolVariantSender {
        Object build(NpcPackets packets, int entityId, boolean value);

        default void accept(NpcPackets packets, Player viewer, int entityId, boolean value) {
            packets.send(viewer, build(packets, entityId, value));
        }
    }

    @FunctionalInterface
    private interface EnumStateSender {
        @Nullable Object build(NpcPackets packets, int entityId, String state);
    }

    @FunctionalInterface
    private interface IntVariantSender {
        Object build(NpcPackets packets, int entityId, int value);

        default void accept(NpcPackets packets, Player viewer, int entityId, int value) {
            packets.send(viewer, build(packets, entityId, value));
        }
    }

    private static final Set<String> KEYS = Set.of(
            KEY_HORSE_COLOR,
            KEY_HORSE_MARKINGS,
            KEY_HORSE_STYLE,
            KEY_LLAMA_VARIANT,
            KEY_SHEEP_COLOR,
            KEY_WOLF_COLLAR,
            KEY_SHULKER_COLOR,
            KEY_SHULKER_PEEK,
            KEY_PANDA_GENE,
            KEY_PARROT_VARIANT,
            KEY_AXOLOTL_VARIANT,
            KEY_FOX_TYPE,
            KEY_RABBIT_TYPE,
            KEY_GOAT_SCREAMING,
            KEY_ALLAY_DANCING,
            KEY_PIGLIN_DANCING,
            KEY_CAMEL_DASH,
            KEY_BEE_NECTAR,
            KEY_VEX_CHARGING,
            KEY_AXOLOTL_PLAYING_DEAD,
            KEY_ILLAGER_CELEBRATING,
            KEY_WOLF_SITTING,
            KEY_CAT_SITTING,
            KEY_PANDA_EATING,
            KEY_FOX_POSE,
            KEY_SNIFFER_STATE,
            KEY_ARMADILLO_STATE,
            KEY_USE_ITEM,
            KEY_SHAKING,
            KEY_SHEEP_SHEARED,
            KEY_BEE_ROLLING,
            KEY_BEE_STUNG,
            KEY_TROPICAL_FISH,
            KEY_AS_SMALL,
            KEY_AS_ARMS,
            KEY_AS_NO_BASEPLATE,
            KEY_AS_MARKER,
            KEY_AS_HEAD,
            KEY_AS_BODY,
            KEY_AS_LEFT_ARM,
            KEY_AS_RIGHT_ARM,
            KEY_AS_LEFT_LEG,
            KEY_AS_RIGHT_LEG,
            KEY_INTERACTION_WIDTH,
            KEY_INTERACTION_HEIGHT,
            KEY_BLOCK,
            KEY_ITEM,
            KEY_TEXT,
            KEY_DISPLAY_SCALE,
            KEY_DISPLAY_BILLBOARD,
            KEY_TEXT_BACKGROUND,
            KEY_TEXT_LINE_WIDTH,
            KEY_DISPLAY_TRANSLATION);
}
