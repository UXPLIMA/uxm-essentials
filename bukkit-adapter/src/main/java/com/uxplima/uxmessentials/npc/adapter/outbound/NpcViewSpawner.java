package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.packet.npc.EquipmentSlot;
import com.uxplima.uxmlib.packet.npc.NamedColor;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.packet.npc.NpcPose;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class NpcViewSpawner {

    private static final int MAX_PROFILE_NAME = 16;

    private final NpcPackets packets;
    private final Logger log;
    private final Map<String, String> warnedBadType = new ConcurrentHashMap<>();

    public NpcViewSpawner(NpcPackets packets, Logger log) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.log = Objects.requireNonNull(log, "log");
    }

    boolean spawn(Player viewer, RenderedNpc rendered) {
        Npc npc = rendered.npc();
        if (npc.isPlayerType()) {
            spawnPlayerForViewer(viewer, rendered);
        } else {
            String typeKey = bukkitTypeKey(npc.entityType());
            if (typeKey == null) {
                warnBadTypeOnce(npc);
                return false;
            }
            spawnMobForViewer(viewer, rendered, typeKey);
        }
        warnedBadType.remove(npc.name().value());
        Position at = npc.location();
        packets.send(viewer, packets.headLook(rendered.entityId(), at.yaw()));
        packets.send(viewer, packets.bodyLook(rendered.entityId(), at.yaw(), at.pitch()));
        applyAppearance(viewer, rendered);
        return true;
    }

    void forget(String npcName) {
        warnedBadType.remove(npcName);
    }

    void forgetAll() {
        warnedBadType.clear();
    }

    private void spawnPlayerForViewer(Player viewer, RenderedNpc rendered) {
        Npc npc = rendered.npc();
        UUID profileId = rendered.profileId();
        Position at = rendered.npc().location();
        TabSkin skin = npc.mirrorSkin() ? viewerSkin(viewer) : tabSkin(npc.skin());
        Object tabAdd = packets.tabAdd(profileId, renderedName(npc), skin, npc.showInTab());
        Object spawn =
                packets.spawnPlayer(rendered.entityId(), profileId, at.x(), at.y(), at.z(), at.yaw(), at.pitch());
        packets.send(viewer, packets.bundle(List.of(tabAdd, spawn)));
    }

    private void spawnMobForViewer(Player viewer, RenderedNpc rendered, String typeKey) {
        Position at = rendered.npc().location();
        packets.send(
                viewer,
                packets.spawnEntity(
                        rendered.entityId(),
                        rendered.profileId(),
                        typeKey,
                        at.x(),
                        at.y(),
                        at.z(),
                        at.yaw(),
                        at.pitch()));
    }

    private void applyAppearance(Player viewer, RenderedNpc rendered) {
        Npc npc = rendered.npc();
        int id = rendered.entityId();
        if (npc.hasEquipment()) {
            packets.send(viewer, packets.equipment(id, resolveEquipment(npc)));
        }
        if (npc.onFire() || npc.glowing() || npc.invisible()) {
            packets.send(viewer, packets.sharedFlags(id, npc.onFire(), npc.glowing(), npc.invisible()));
        }
        applyTeam(viewer, npc);
        if (npc.silent()) {
            packets.send(viewer, packets.silent(id, true));
        }
        applyShape(viewer, rendered, npc);
        NpcTypeData.apply(packets, viewer, id, npc, log);
    }

    private void applyTeam(Player viewer, Npc npc) {
        NamedColor color = npc.glowing() && npc.hasGlowColor() ? parseColor(npc.glowColor()) : null;
        boolean hideNametag = npc.displayNameHidden();
        if (color == null && npc.collidable() && !hideNametag) {
            return;
        }
        packets.send(viewer, packets.team(glowTeam(npc), renderedName(npc), color, npc.collidable(), hideNametag));
    }

    private void applyShape(Player viewer, RenderedNpc rendered, Npc npc) {
        if (npc.hasPose()) {
            NpcPose pose = parsePose(npc.pose());
            if (pose != null) {
                packets.send(viewer, packets.pose(rendered.entityId(), pose));
            }
        }
        if (npc.hasScale()) {
            packets.send(viewer, packets.scale(rendered.entityId(), npc.scale()));
        }
    }

    private void warnBadTypeOnce(Npc npc) {
        String name = npc.name().value();
        String badType = npc.entityType();
        if (!badType.equals(warnedBadType.put(name, badType))) {
            log.warn("NPC {} has an unknown entity type {}, skipping its spawn", name, badType);
        }
    }

    private static String profileName(Npc npc) {
        String name = npc.name().value();
        return name.length() <= MAX_PROFILE_NAME ? name : name.substring(0, MAX_PROFILE_NAME);
    }

    private static String renderedName(Npc npc) {
        if (!npc.hasDisplayName()) {
            return profileName(npc);
        }
        String shown = Objects.requireNonNull(npc.displayName(), "displayName").strip();
        return shown.length() <= MAX_PROFILE_NAME ? shown : shown.substring(0, MAX_PROFILE_NAME);
    }

    private static @Nullable TabSkin tabSkin(@Nullable NpcSkin skin) {
        if (skin == null) {
            return null;
        }
        if (skin.slim()) {
            Optional<String> slimValue = NpcSkinModel.slimTexture(skin.texture());
            if (slimValue.isPresent()) {
                return TabSkin.unsigned(slimValue.get());
            }
        }
        return new TabSkin(skin.texture(), skin.signature());
    }

    private static @Nullable TabSkin viewerSkin(Player viewer) {
        return BukkitNpcSkins.of(viewer)
                .map(skin -> new TabSkin(skin.texture(), skin.signature()))
                .orElse(null);
    }

    private static Map<EquipmentSlot, ItemStack> resolveEquipment(Npc npc) {
        Map<EquipmentSlot, ItemStack> resolved = new EnumMap<>(EquipmentSlot.class);
        for (Map.Entry<com.uxplima.uxmessentials.npc.domain.EquipmentSlot, String> entry :
                npc.equipment().entrySet()) {
            EquipmentSlot slot = toPacketSlot(entry.getKey());
            EquipmentPayloads.resolve(entry.getValue()).ifPresent(item -> resolved.put(slot, item));
        }
        return resolved;
    }

    private static EquipmentSlot toPacketSlot(com.uxplima.uxmessentials.npc.domain.EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> EquipmentSlot.MAINHAND;
            case OFFHAND -> EquipmentSlot.OFFHAND;
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
        };
    }

    private static @Nullable NamedColor parseColor(@Nullable String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return NamedColor.valueOf(name.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    private static @Nullable NpcPose parsePose(String name) {
        try {
            return NpcPose.valueOf(name.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    private static String glowTeam(Npc npc) {
        return profileName(npc);
    }

    private static @Nullable String bukkitTypeKey(String entityTypeName) {
        try {
            return EntityType.valueOf(entityTypeName.toUpperCase(Locale.ROOT))
                    .getKey()
                    .asString();
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }
}
