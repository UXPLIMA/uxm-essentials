package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bukkit.entity.Breedable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class NpcTypeData {

    static final String KEY_BABY = "baby";
    static final String KEY_SIZE = "size";
    static final String KEY_CHARGED = "charged";
    static final String KEY_VILLAGER_TYPE = "villager_type";
    static final String KEY_VILLAGER_PROFESSION = "villager_profession";
    static final String KEY_VILLAGER_LEVEL = "villager_level";

    private static final String DEFAULT_VILLAGER_TYPE = "plains";
    private static final String DEFAULT_VILLAGER_PROFESSION = "none";
    private static final int DEFAULT_VILLAGER_LEVEL = 1;
    private static final int MAX_VILLAGER_LEVEL = 5;
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 16;

    private static final Set<EntityType> ZOMBIE_FAMILY = Set.of(
            EntityType.ZOMBIE,
            EntityType.HUSK,
            EntityType.DROWNED,
            EntityType.ZOMBIE_VILLAGER,
            EntityType.ZOMBIFIED_PIGLIN);

    private NpcTypeData() {}

    static void apply(NpcPackets packets, Player viewer, int entityId, Npc npc, Logger log) {
        if (!npc.hasTypeData()) {
            return;
        }
        EntityType type = resolveType(npc.entityType());
        if (type == null) {
            return;
        }
        Map<String, String> data = npc.typeData();
        applyBaby(packets, viewer, entityId, type, data, npc, log);
        applySize(packets, viewer, entityId, type, data, npc, log);
        applyCharged(packets, viewer, entityId, type, data, npc, log);
        applyVillager(packets, viewer, entityId, type, data);
        NpcVariantData.apply(packets, viewer, entityId, type, data, npc, log);
    }

    private static void applyBaby(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_BABY);
        if (value == null) {
            return;
        }
        boolean baby = Boolean.parseBoolean(value.strip());
        if (isBreedable(type)) {
            packets.send(viewer, packets.baby(id, baby));
        } else if (ZOMBIE_FAMILY.contains(type)) {
            packets.send(viewer, packets.zombieBaby(id, baby));
        } else if (type == EntityType.PIGLIN) {
            packets.send(viewer, packets.piglinBaby(id, baby));
        } else if (type == EntityType.ZOGLIN) {
            packets.send(viewer, packets.zoglinBaby(id, baby));
        } else {
            skip(log, npc, KEY_BABY, type, "type has no baby form at a known data index");
        }
    }

    private static void applySize(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_SIZE);
        if (value == null) {
            return;
        }
        if (!isSlime(type)) {
            skip(log, npc, KEY_SIZE, type, "type is not a slime or magma cube");
            return;
        }
        Integer size = parseInt(value);
        if (size == null) {
            skip(log, npc, KEY_SIZE, type, "value is not an integer: " + value);
            return;
        }
        packets.send(viewer, packets.slimeSize(id, Math.clamp(size, MIN_SIZE, MAX_SIZE)));
    }

    private static void applyCharged(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        String value = data.get(KEY_CHARGED);
        if (value == null) {
            return;
        }
        if (type != EntityType.CREEPER) {
            skip(log, npc, KEY_CHARGED, type, "type is not a creeper");
            return;
        }
        packets.send(viewer, packets.charged(id, Boolean.parseBoolean(value.strip())));
    }

    private static void applyVillager(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data) {
        boolean any = data.containsKey(KEY_VILLAGER_TYPE)
                || data.containsKey(KEY_VILLAGER_PROFESSION)
                || data.containsKey(KEY_VILLAGER_LEVEL);
        if (!any || type != EntityType.VILLAGER) {
            return;
        }
        String villagerType = data.getOrDefault(KEY_VILLAGER_TYPE, DEFAULT_VILLAGER_TYPE);
        String profession = data.getOrDefault(KEY_VILLAGER_PROFESSION, DEFAULT_VILLAGER_PROFESSION);
        Integer level = parseInt(data.get(KEY_VILLAGER_LEVEL));
        int badge =
                level == null ? DEFAULT_VILLAGER_LEVEL : Math.clamp(level, DEFAULT_VILLAGER_LEVEL, MAX_VILLAGER_LEVEL);
        packets.send(viewer, packets.villagerData(id, villagerType, profession, badge));
    }

    public static boolean isKnownKey(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case KEY_BABY, KEY_SIZE, KEY_CHARGED, KEY_VILLAGER_TYPE, KEY_VILLAGER_PROFESSION, KEY_VILLAGER_LEVEL ->
                true;
            default -> NpcVariantData.isKnownKey(key);
        };
    }

    public static boolean isValidValue(String key, String value) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case KEY_BABY, KEY_CHARGED -> isBoolean(value);
            case KEY_SIZE, KEY_VILLAGER_LEVEL -> isPositiveInt(value);
            case KEY_VILLAGER_TYPE, KEY_VILLAGER_PROFESSION -> !value.isBlank();
            default -> NpcVariantData.isKnownKey(key) && NpcVariantData.isValidValue(key, value);
        };
    }

    private static boolean isBoolean(String value) {
        String trimmed = value.strip().toLowerCase(Locale.ROOT);
        return trimmed.equals("true") || trimmed.equals("false");
    }

    private static boolean isPositiveInt(String value) {
        Integer parsed = parseInt(value);
        return parsed != null && parsed > 0;
    }

    private static boolean isBreedable(EntityType type) {
        Class<?> entityClass = type.getEntityClass();
        return entityClass != null && Breedable.class.isAssignableFrom(entityClass);
    }

    private static boolean isSlime(EntityType type) {
        Class<?> entityClass = type.getEntityClass();
        return entityClass != null && Slime.class.isAssignableFrom(entityClass);
    }

    private static @Nullable EntityType resolveType(String entityTypeName) {
        try {
            return EntityType.valueOf(entityTypeName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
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

    private static void skip(Logger log, Npc npc, String key, EntityType type, String reason) {
        log.debug("NPC {} skips type-data {} on a {} NPC ({})", npc.name().value(), key, type.name(), reason);
    }
}
