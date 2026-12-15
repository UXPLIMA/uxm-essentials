package com.uxplima.uxmessentials.npc.domain;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record NpcAppearance(
        @Nullable NpcSkin skin,
        String entityType,
        Map<EquipmentSlot, String> equipment,
        boolean glowing,
        @Nullable String glowColor,
        String pose,
        double scale,
        Map<String, String> typeData,
        @Nullable String displayName,
        boolean mirrorSkin,
        boolean collidable,
        boolean showInTab,
        @Nullable Double viewDistance,
        @Nullable Double turnDistance,
        boolean onFire,
        boolean invisible,
        boolean silent) {

    public static final String DEFAULT_ENTITY_TYPE = "PLAYER";

    public static final String DEFAULT_POSE = "STANDING";

    public static final double DEFAULT_SCALE = 1.0;

    public NpcAppearance {
        equipment = copyEquipment(equipment);
        entityType = normalizeType(entityType);
        pose = normalizePose(pose);
        scale = validateScale(scale);
        typeData = copyTypeData(typeData);
        displayName = normalizeDisplayName(displayName);
        viewDistance = validateDistance(viewDistance, "viewDistance");
        turnDistance = validateDistance(turnDistance, "turnDistance");
    }

    public NpcAppearance(
            @Nullable NpcSkin skin,
            String entityType,
            Map<EquipmentSlot, String> equipment,
            boolean glowing,
            @Nullable String glowColor,
            String pose,
            double scale,
            Map<String, String> typeData) {
        this(
                skin,
                entityType,
                equipment,
                glowing,
                glowColor,
                pose,
                scale,
                typeData,
                null,
                false,
                false,
                false,
                null,
                null,
                false,
                false,
                false);
    }

    static NpcAppearance defaults(@Nullable NpcSkin skin) {
        return new NpcAppearance(
                skin, DEFAULT_ENTITY_TYPE, Map.of(), false, null, DEFAULT_POSE, DEFAULT_SCALE, Map.of());
    }

    NpcAppearanceBuilder toBuilder() {
        return new NpcAppearanceBuilder(this);
    }

    NpcAppearance withSkin(@Nullable NpcSkin newSkin) {
        return toBuilder().skin(newSkin).build();
    }

    NpcAppearance withEntityType(String newEntityType) {
        return toBuilder().entityType(newEntityType).build();
    }

    NpcAppearance withEquipment(EquipmentSlot slot, @Nullable String itemToken) {
        Objects.requireNonNull(slot, "slot");
        Map<EquipmentSlot, String> updated = new EnumMap<>(EquipmentSlot.class);
        updated.putAll(equipment);
        if (itemToken == null || itemToken.isBlank()) {
            updated.remove(slot);
        } else {
            updated.put(slot, itemToken);
        }
        return toBuilder().equipment(updated).build();
    }

    NpcAppearance withEquipmentCleared() {
        return toBuilder().equipment(Map.of()).build();
    }

    NpcAppearance withGlowing(boolean newGlowing) {
        return toBuilder().glowing(newGlowing).build();
    }

    NpcAppearance withGlowColor(@Nullable String newColor) {
        return toBuilder()
                .glowColor(newColor == null || newColor.isBlank() ? null : newColor)
                .build();
    }

    NpcAppearance withPose(String newPose) {
        return toBuilder().pose(newPose).build();
    }

    NpcAppearance withScale(double newScale) {
        return toBuilder().scale(newScale).build();
    }

    NpcAppearance withDisplayName(@Nullable String newDisplayName) {
        return toBuilder().displayName(newDisplayName).build();
    }

    NpcAppearance withMirrorSkin(boolean newMirrorSkin) {
        return toBuilder().mirrorSkin(newMirrorSkin).build();
    }

    NpcAppearance withCollidable(boolean newCollidable) {
        return toBuilder().collidable(newCollidable).build();
    }

    NpcAppearance withShowInTab(boolean newShowInTab) {
        return toBuilder().showInTab(newShowInTab).build();
    }

    NpcAppearance withViewDistance(@Nullable Double newViewDistance) {
        return toBuilder().viewDistance(newViewDistance).build();
    }

    NpcAppearance withTurnDistance(@Nullable Double newTurnDistance) {
        return toBuilder().turnDistance(newTurnDistance).build();
    }

    NpcAppearance withOnFire(boolean newOnFire) {
        return toBuilder().onFire(newOnFire).build();
    }

    NpcAppearance withInvisible(boolean newInvisible) {
        return toBuilder().invisible(newInvisible).build();
    }

    NpcAppearance withSilent(boolean newSilent) {
        return toBuilder().silent(newSilent).build();
    }

    NpcAppearance withTypeData(String key, @Nullable String value) {
        String trimmedKey = Objects.requireNonNull(key, "key").strip();
        if (trimmedKey.isEmpty()) {
            throw new IllegalArgumentException("type-data key must not be blank");
        }
        Map<String, String> updated = new LinkedHashMap<>(typeData);
        if (value == null || value.isBlank()) {
            updated.remove(trimmedKey);
        } else {
            updated.put(trimmedKey, value);
        }
        return toBuilder().typeData(updated).build();
    }

    boolean isPlayerType() {
        return DEFAULT_ENTITY_TYPE.equals(entityType);
    }

    boolean hasSkin() {
        return skin != null;
    }

    boolean hasEquipment() {
        return !equipment.isEmpty();
    }

    boolean hasGlowColor() {
        return glowColor != null && !glowColor.isBlank();
    }

    boolean hasPose() {
        return !DEFAULT_POSE.equals(pose);
    }

    boolean hasScale() {
        return Double.compare(scale, DEFAULT_SCALE) != 0;
    }

    boolean hasTypeData() {
        return !typeData.isEmpty();
    }

    boolean hasDisplayName() {
        return displayName != null && !displayName.isBlank();
    }

    boolean displayNameHidden() {
        return displayName != null && displayName.isBlank();
    }

    private static String normalizeType(String entityType) {
        Objects.requireNonNull(entityType, "entityType");
        String trimmed = entityType.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("entityType must not be blank");
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }

    private static String normalizePose(String pose) {
        Objects.requireNonNull(pose, "pose");
        String trimmed = pose.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("pose must not be blank");
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }

    private static double validateScale(double scale) {
        if (!Double.isFinite(scale) || scale <= 0.0) {
            throw new IllegalArgumentException("scale must be finite and positive, was " + scale);
        }
        return scale;
    }

    private static @Nullable Double validateDistance(@Nullable Double distance, String name) {
        if (distance == null) {
            return null;
        }
        if (!Double.isFinite(distance) || distance < 0.0) {
            throw new IllegalArgumentException(name + " must be finite and non-negative, was " + distance);
        }
        return distance;
    }

    private static @Nullable String normalizeDisplayName(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        if (stripped.equals("-")
                || stripped.equalsIgnoreCase("none")
                || stripped.equalsIgnoreCase("clear")
                || stripped.equalsIgnoreCase("empty")
                || stripped.isEmpty()) {
            return " ";
        }
        if (stripped.equalsIgnoreCase("default") || stripped.equalsIgnoreCase("reset")) {
            return null;
        }
        return stripped;
    }

    private static Map<EquipmentSlot, String> copyEquipment(@Nullable Map<EquipmentSlot, String> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(new EnumMap<>(source));
    }

    private static Map<String, String> copyTypeData(@Nullable Map<String, String> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(source);
    }
}
