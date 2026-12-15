package com.uxplima.uxmessentials.persistence.npc;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.uxplima.uxmessentials.npc.domain.EquipmentSlot;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcAppearance;
import com.uxplima.uxmessentials.npc.domain.NpcBehavior;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.NpcRecord;
import com.uxplima.uxmessentials.persistence.runtime.StoredScope;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmessentials.shared.domain.action.ClickTrigger;
import org.jooq.Record;
import org.jspecify.annotations.Nullable;

final class NpcRows {

    private static final com.uxplima.uxmessentials.persistence.jooq.tables.Npc NPC =
            com.uxplima.uxmessentials.persistence.jooq.tables.Npc.NPC;

    private NpcRows() {}

    static Npc toNpc(Record row, List<ClickAction> orderedActions, Map<String, String> typeData) {
        WorldRef world = new WorldRef(UUID.fromString(row.get(NPC.WORLD)), row.get(NPC.WORLD_NAME));
        Position position = new Position(
                world, row.get(NPC.X), row.get(NPC.Y), row.get(NPC.Z), row.get(NPC.YAW), row.get(NPC.PITCH));
        NpcAppearance appearance = new NpcAppearance(
                skinOf(row.get(NPC.SKIN_TEXTURE), row.get(NPC.SKIN_SIGNATURE), row.get(NPC.SKIN_SLIM)),
                row.get(NPC.ENTITY_TYPE),
                equipmentOf(row),
                row.get(NPC.GLOWING) != 0,
                row.get(NPC.GLOW_COLOR),
                row.get(NPC.POSE),
                row.get(NPC.SCALE),
                typeData,
                row.get(NPC.DISPLAY_NAME),
                row.get(NPC.MIRROR_SKIN) != 0,
                row.get(NPC.COLLIDABLE) != 0,
                row.get(NPC.SHOW_IN_TAB) != 0,
                widen(row.get(NPC.VIEW_DISTANCE)),
                widen(row.get(NPC.TURN_DISTANCE)),
                row.get(NPC.ON_FIRE) != 0,
                row.get(NPC.INVISIBLE) != 0,
                row.get(NPC.SILENT) != 0);
        NpcBehavior behavior = new NpcBehavior(
                row.get(NPC.CLICK_COMMAND),
                row.get(NPC.LOOK_AT_PLAYER) != 0,
                orderedActions,
                row.get(NPC.INTERACTION_COOLDOWN_MILLIS));
        return new Npc(
                NpcName.of(row.get(NPC.NAME)),
                position,
                appearance,
                behavior,
                Instant.ofEpochMilli(row.get(NPC.CREATED_AT)),
                ownerOf(row.get(NPC.OWNER_UUID)),
                StoredScope.read(row.get(NPC.SCOPE)));
    }

    static void apply(NpcRecord record, Npc npc) {
        Position location = npc.location();
        NpcSkin skin = npc.skin();
        Map<EquipmentSlot, String> equipment = npc.equipment();
        record.setName(npc.name().value())
                .setWorld(location.world().uid().toString())
                .setWorldName(location.world().name())
                .setX(location.x())
                .setY(location.y())
                .setZ(location.z())
                .setYaw(location.yaw())
                .setPitch(location.pitch())
                .setSkinTexture(skin == null ? null : skin.texture())
                .setSkinSignature(skin == null ? null : skin.signature())
                .setSkinSlim((short) (skin != null && skin.slim() ? 1 : 0))
                .setClickCommand(npc.clickCommand())
                .setLookAtPlayer((short) (npc.lookAtPlayer() ? 1 : 0))
                .setInteractionCooldownMillis(npc.interactionCooldownMillis())
                .setEquipMainhandB64(equipment.get(EquipmentSlot.MAINHAND))
                .setEquipOffhandB64(equipment.get(EquipmentSlot.OFFHAND))
                .setEquipHeadB64(equipment.get(EquipmentSlot.HEAD))
                .setEquipChestB64(equipment.get(EquipmentSlot.CHEST))
                .setEquipLegsB64(equipment.get(EquipmentSlot.LEGS))
                .setEquipFeetB64(equipment.get(EquipmentSlot.FEET))
                .setGlowing((short) (npc.glowing() ? 1 : 0))
                .setGlowColor(npc.glowColor())
                .setEntityType(npc.entityType())
                .setPose(npc.pose())
                .setScale((float) npc.scale())
                .setDisplayName(npc.displayName())
                .setMirrorSkin((short) (npc.mirrorSkin() ? 1 : 0))
                .setCollidable((short) (npc.collidable() ? 1 : 0))
                .setShowInTab((short) (npc.showInTab() ? 1 : 0))
                .setOnFire((short) (npc.onFire() ? 1 : 0))
                .setInvisible((short) (npc.invisible() ? 1 : 0))
                .setSilent((short) (npc.silent() ? 1 : 0))
                .setViewDistance(narrow(npc.viewDistance()))
                .setTurnDistance(narrow(npc.turnDistance()))
                .setOwnerUuid(npc.owner() == null ? null : npc.owner().toString())
                .setScope(StoredScope.write(npc.scope()))
                .setCreatedAt(npc.createdAt().toEpochMilli());
    }

    private static @Nullable UUID ownerOf(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException notAUuid) {
            return null;
        }
    }

    private static @Nullable NpcSkin skinOf(@Nullable String texture, @Nullable String signature, short slim) {
        if (texture == null || texture.isBlank()) {
            return null;
        }
        return new NpcSkin(texture, signature, slim != 0);
    }

    private static @Nullable Double widen(@Nullable Float value) {
        return value == null ? null : value.doubleValue();
    }

    private static @Nullable Float narrow(@Nullable Double value) {
        return value == null ? null : value.floatValue();
    }

    private static Map<EquipmentSlot, String> equipmentOf(Record row) {
        Map<EquipmentSlot, String> equipment = new EnumMap<>(EquipmentSlot.class);
        put(equipment, EquipmentSlot.MAINHAND, row.get(NPC.EQUIP_MAINHAND_B64), row.get(NPC.EQUIP_MAINHAND));
        put(equipment, EquipmentSlot.OFFHAND, row.get(NPC.EQUIP_OFFHAND_B64), row.get(NPC.EQUIP_OFFHAND));
        put(equipment, EquipmentSlot.HEAD, row.get(NPC.EQUIP_HEAD_B64), row.get(NPC.EQUIP_HEAD));
        put(equipment, EquipmentSlot.CHEST, row.get(NPC.EQUIP_CHEST_B64), row.get(NPC.EQUIP_CHEST));
        put(equipment, EquipmentSlot.LEGS, row.get(NPC.EQUIP_LEGS_B64), row.get(NPC.EQUIP_LEGS));
        put(equipment, EquipmentSlot.FEET, row.get(NPC.EQUIP_FEET_B64), row.get(NPC.EQUIP_FEET));
        return equipment;
    }

    private static void put(
            Map<EquipmentSlot, String> equipment, EquipmentSlot slot, @Nullable String token, @Nullable String legacy) {
        String value = token != null && !token.isBlank() ? token : legacy;
        if (value != null && !value.isBlank()) {
            equipment.put(slot, value);
        }
    }

    static @Nullable ClickAction toAction(String trigger, String type, String value) {
        ClickTrigger clickTrigger = enumOrNull(ClickTrigger.class, trigger);
        ClickActionType actionType = enumOrNull(ClickActionType.class, type);
        if (clickTrigger == null || actionType == null) {
            return null;
        }
        return new ClickAction(clickTrigger, actionType, value);
    }

    private static <E extends Enum<E>> @Nullable E enumOrNull(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }
}
