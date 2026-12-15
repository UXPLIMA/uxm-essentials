package com.uxplima.uxmessentials.npc.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import org.jspecify.annotations.Nullable;

public record Npc(
        NpcName name,
        Position location,
        NpcAppearance appearance,
        NpcBehavior behavior,
        Instant createdAt,
        @Nullable UUID owner,
        @Nullable ServerScope scope) {

    public static final String DEFAULT_ENTITY_TYPE = NpcAppearance.DEFAULT_ENTITY_TYPE;

    public static final String DEFAULT_POSE = NpcAppearance.DEFAULT_POSE;

    public static final double DEFAULT_SCALE = NpcAppearance.DEFAULT_SCALE;

    public Npc {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(behavior, "behavior");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public Npc(
            NpcName name,
            Position location,
            @Nullable NpcSkin skin,
            @Nullable String clickCommand,
            boolean lookAtPlayer,
            Map<EquipmentSlot, String> equipment,
            boolean glowing,
            @Nullable String glowColor,
            List<ClickAction> actions,
            String entityType,
            String pose,
            double scale,
            Map<String, String> typeData,
            Instant createdAt) {
        this(
                name,
                location,
                new NpcAppearance(skin, entityType, equipment, glowing, glowColor, pose, scale, typeData),
                new NpcBehavior(clickCommand, lookAtPlayer, actions),
                createdAt,
                null,
                null);
    }

    public static Npc create(NpcName name, Position location, @Nullable NpcSkin skin, Instant createdAt) {
        return new Npc(name, location, NpcAppearance.defaults(skin), NpcBehavior.defaults(), createdAt, null, null);
    }

    public @Nullable NpcSkin skin() {
        return appearance.skin();
    }

    public Map<EquipmentSlot, String> equipment() {
        return appearance.equipment();
    }

    public boolean glowing() {
        return appearance.glowing();
    }

    public @Nullable String glowColor() {
        return appearance.glowColor();
    }

    public String entityType() {
        return appearance.entityType();
    }

    public String pose() {
        return appearance.pose();
    }

    public double scale() {
        return appearance.scale();
    }

    public Map<String, String> typeData() {
        return appearance.typeData();
    }

    public @Nullable String displayName() {
        return appearance.displayName();
    }

    public boolean mirrorSkin() {
        return appearance.mirrorSkin();
    }

    public boolean collidable() {
        return appearance.collidable();
    }

    public boolean showInTab() {
        return appearance.showInTab();
    }

    public @Nullable Double viewDistance() {
        return appearance.viewDistance();
    }

    public @Nullable Double turnDistance() {
        return appearance.turnDistance();
    }

    public boolean onFire() {
        return appearance.onFire();
    }

    public boolean invisible() {
        return appearance.invisible();
    }

    public boolean silent() {
        return appearance.silent();
    }

    public @Nullable String clickCommand() {
        return behavior.clickCommand();
    }

    public boolean lookAtPlayer() {
        return behavior.lookAtPlayer();
    }

    public List<ClickAction> actions() {
        return behavior.actions();
    }

    public long interactionCooldownMillis() {
        return behavior.interactionCooldownMillis();
    }

    public Npc movedTo(Position newLocation) {
        Objects.requireNonNull(newLocation, "newLocation");
        return new Npc(name, newLocation, appearance, behavior, createdAt, owner, scope);
    }

    public Npc withOwner(@Nullable UUID newOwner) {
        return new Npc(name, location, appearance, behavior, createdAt, newOwner, scope);
    }

    public Npc withScope(@Nullable ServerScope newScope) {
        return new Npc(name, location, appearance, behavior, createdAt, owner, newScope);
    }

    public boolean shownOn(LocalServer local) {
        return local.covers(scope);
    }

    public boolean hasOwner() {
        return owner != null;
    }

    public Npc withSkin(@Nullable NpcSkin newSkin) {
        return new Npc(name, location, appearance.withSkin(newSkin), behavior, createdAt, owner, scope);
    }

    public Npc withClickCommand(@Nullable String newCommand) {
        return new Npc(name, location, appearance, behavior.withClickCommand(newCommand), createdAt, owner, scope);
    }

    public Npc withLookAtPlayer(boolean newLookAtPlayer) {
        return new Npc(name, location, appearance, behavior.withLookAtPlayer(newLookAtPlayer), createdAt, owner, scope);
    }

    public Npc withEntityType(String newEntityType) {
        return new Npc(name, location, appearance.withEntityType(newEntityType), behavior, createdAt, owner, scope);
    }

    public Npc withEquipment(EquipmentSlot slot, @Nullable String itemToken) {
        return new Npc(name, location, appearance.withEquipment(slot, itemToken), behavior, createdAt, owner, scope);
    }

    public Npc withEquipmentCleared() {
        return new Npc(name, location, appearance.withEquipmentCleared(), behavior, createdAt, owner, scope);
    }

    public Npc withGlowing(boolean newGlowing) {
        return new Npc(name, location, appearance.withGlowing(newGlowing), behavior, createdAt, owner, scope);
    }

    public Npc withGlowColor(@Nullable String newColor) {
        return new Npc(name, location, appearance.withGlowColor(newColor), behavior, createdAt, owner, scope);
    }

    public Npc withPose(String newPose) {
        return new Npc(name, location, appearance.withPose(newPose), behavior, createdAt, owner, scope);
    }

    public Npc withScale(double newScale) {
        return new Npc(name, location, appearance.withScale(newScale), behavior, createdAt, owner, scope);
    }

    public Npc withTypeData(String key, @Nullable String value) {
        return new Npc(name, location, appearance.withTypeData(key, value), behavior, createdAt, owner, scope);
    }

    public Npc withDisplayName(@Nullable String newDisplayName) {
        return new Npc(name, location, appearance.withDisplayName(newDisplayName), behavior, createdAt, owner, scope);
    }

    public Npc withMirrorSkin(boolean newMirrorSkin) {
        return new Npc(name, location, appearance.withMirrorSkin(newMirrorSkin), behavior, createdAt, owner, scope);
    }

    public Npc withCollidable(boolean newCollidable) {
        return new Npc(name, location, appearance.withCollidable(newCollidable), behavior, createdAt, owner, scope);
    }

    public Npc withShowInTab(boolean newShowInTab) {
        return new Npc(name, location, appearance.withShowInTab(newShowInTab), behavior, createdAt, owner, scope);
    }

    public Npc withViewDistance(@Nullable Double newViewDistance) {
        return new Npc(name, location, appearance.withViewDistance(newViewDistance), behavior, createdAt, owner, scope);
    }

    public Npc withTurnDistance(@Nullable Double newTurnDistance) {
        return new Npc(name, location, appearance.withTurnDistance(newTurnDistance), behavior, createdAt, owner, scope);
    }

    public Npc withOnFire(boolean newOnFire) {
        return new Npc(name, location, appearance.withOnFire(newOnFire), behavior, createdAt, owner, scope);
    }

    public Npc withInvisible(boolean newInvisible) {
        return new Npc(name, location, appearance.withInvisible(newInvisible), behavior, createdAt, owner, scope);
    }

    public Npc withSilent(boolean newSilent) {
        return new Npc(name, location, appearance.withSilent(newSilent), behavior, createdAt, owner, scope);
    }

    public Npc withInteractionCooldownMillis(long newCooldownMillis) {
        return new Npc(
                name,
                location,
                appearance,
                behavior.withInteractionCooldownMillis(newCooldownMillis),
                createdAt,
                owner,
                scope);
    }

    public Npc withActionAdded(ClickAction action) {
        return new Npc(name, location, appearance, behavior.withActionAdded(action), createdAt, owner, scope);
    }

    public Npc withActionRemovedAt(int index) {
        return new Npc(name, location, appearance, behavior.withActionRemovedAt(index), createdAt, owner, scope);
    }

    public Npc withActionsCleared() {
        return new Npc(name, location, appearance, behavior.withActionsCleared(), createdAt, owner, scope);
    }

    public Npc withActionInsertedAt(int index, ClickAction action) {
        return new Npc(
                name, location, appearance, behavior.withActionInsertedAt(index, action), createdAt, owner, scope);
    }

    public Npc withActionSetAt(int index, ClickAction action) {
        return new Npc(name, location, appearance, behavior.withActionSetAt(index, action), createdAt, owner, scope);
    }

    public Npc withActionMoved(int from, int to) {
        return new Npc(name, location, appearance, behavior.withActionMoved(from, to), createdAt, owner, scope);
    }

    public boolean isPlayerType() {
        return appearance.isPlayerType();
    }

    public boolean hasSkin() {
        return appearance.hasSkin();
    }

    public boolean hasClickCommand() {
        return behavior.hasClickCommand();
    }

    public boolean hasEquipment() {
        return appearance.hasEquipment();
    }

    public boolean hasGlowColor() {
        return appearance.hasGlowColor();
    }

    public boolean hasActions() {
        return behavior.hasActions();
    }

    public boolean hasPose() {
        return appearance.hasPose();
    }

    public boolean hasScale() {
        return appearance.hasScale();
    }

    public boolean hasTypeData() {
        return appearance.hasTypeData();
    }

    public boolean hasDisplayName() {
        return appearance.hasDisplayName();
    }

    public boolean displayNameHidden() {
        return appearance.displayNameHidden();
    }
}
