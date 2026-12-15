package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class NpcNameVariantData {

    static final String KEY_CAT_VARIANT = "cat_variant";
    static final String KEY_FROG_VARIANT = "frog_variant";
    static final String KEY_WOLF_VARIANT = "wolf_variant";
    static final String KEY_CHICKEN_VARIANT = "chicken_variant";
    static final String KEY_COW_VARIANT = "cow_variant";
    static final String KEY_PIG_VARIANT = "pig_variant";

    static final List<String> WOLF_VARIANTS =
            List.of("pale", "spotted", "snowy", "black", "ashen", "rusty", "woods", "chestnut", "striped");

    static final List<String> TEMPERATURE_VARIANTS = List.of("temperate", "warm", "cold");

    static final List<String> CAT_VARIANTS = List.of(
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

    static final List<String> FROG_VARIANTS = List.of("temperate", "warm", "cold");

    private static final List<NameVariant> NAME_VARIANTS = List.of(
            new NameVariant(KEY_CAT_VARIANT, EntityType.CAT, Set.copyOf(CAT_VARIANTS), NpcPackets::catVariant),
            new NameVariant(KEY_FROG_VARIANT, EntityType.FROG, Set.copyOf(FROG_VARIANTS), NpcPackets::frogVariant),
            new NameVariant(KEY_WOLF_VARIANT, EntityType.WOLF, Set.copyOf(WOLF_VARIANTS), NpcPackets::wolfVariant),
            new NameVariant(
                    KEY_CHICKEN_VARIANT,
                    EntityType.CHICKEN,
                    Set.copyOf(TEMPERATURE_VARIANTS),
                    NpcPackets::chickenVariant),
            new NameVariant(KEY_COW_VARIANT, EntityType.COW, Set.copyOf(TEMPERATURE_VARIANTS), NpcPackets::cowVariant),
            new NameVariant(KEY_PIG_VARIANT, EntityType.PIG, Set.copyOf(TEMPERATURE_VARIANTS), NpcPackets::pigVariant));

    private NpcNameVariantData() {}

    static void apply(
            NpcPackets packets, Player viewer, int id, EntityType type, Map<String, String> data, Npc npc, Logger log) {
        for (NameVariant variant : NAME_VARIANTS) {
            applyVariant(packets, viewer, id, type, data, npc, log, variant);
        }
    }

    private static void applyVariant(
            NpcPackets packets,
            Player viewer,
            int id,
            EntityType type,
            Map<String, String> data,
            Npc npc,
            Logger log,
            NameVariant variant) {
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
        String name = value.strip().toLowerCase(Locale.ROOT);
        if (!variant.names().contains(name)) {
            skip(log, npc, variant.key(), type, "value is not a known variant: " + value);
            return;
        }
        Object packet = variant.send().build(packets, id, name);
        if (packet != null) {
            packets.send(viewer, packet);
        }
    }

    static boolean isKnownKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        return byKey(lower) != null;
    }

    static boolean isValidValue(String key, String value) {
        NameVariant variant = byKey(key.toLowerCase(Locale.ROOT));
        return variant != null && variant.names().contains(value.strip().toLowerCase(Locale.ROOT));
    }

    private static @Nullable NameVariant byKey(String key) {
        for (NameVariant variant : NAME_VARIANTS) {
            if (variant.key().equals(key)) {
                return variant;
            }
        }
        return null;
    }

    private static void skip(Logger log, Npc npc, String key, EntityType type, String reason) {
        log.debug("NPC {} skips variant-data {} on a {} NPC ({})", npc.name().value(), key, type.name(), reason);
    }

    private record NameVariant(String key, EntityType type, Set<String> names, NameVariantSender send) {}

    @FunctionalInterface
    private interface NameVariantSender {
        @Nullable Object build(NpcPackets packets, int entityId, String name);
    }
}
