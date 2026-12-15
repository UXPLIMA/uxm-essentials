package com.uxplima.uxmessentials.kits.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record KitDefinition(
        KitId id,
        List<KitItem> items,
        Duration cooldown,
        boolean oneTime,
        boolean permission,
        KitCost cost,
        ItemDisplay display,
        List<String> commands,
        Optional<String> sound,
        Optional<String> particles,
        boolean firstJoin,
        boolean autoEquip,
        Optional<String> categoryId,
        java.math.BigDecimal claimMoney,
        String claimMoneyCurrency,
        java.util.Map<String, Duration> permissionCooldowns,
        int priority,
        ItemDisplay noPermission,
        ItemDisplay cooldownDisplay,
        ItemDisplay claimed,
        ItemDisplay unaffordable,
        Optional<String> customPermission,
        List<KitVariant> variants,
        boolean preview,
        boolean closeOnClaim,
        List<KitRequirement> requirements,
        ItemDisplay requirementsDisplay,
        List<KitAction> claimActions,
        List<KitAction> denyActions,
        KitSchedule schedule,
        int stockLimit,
        boolean parsePlaceholders,
        KitFullPolicy onFull,
        boolean unlockOnce) {

    public KitDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(particles, "particles");
        Objects.requireNonNull(categoryId, "categoryId");
        Objects.requireNonNull(claimMoney, "claimMoney");
        Objects.requireNonNull(claimMoneyCurrency, "claimMoneyCurrency");
        Objects.requireNonNull(permissionCooldowns, "permissionCooldowns");
        Objects.requireNonNull(noPermission, "noPermission");
        Objects.requireNonNull(cooldownDisplay, "cooldownDisplay");
        Objects.requireNonNull(claimed, "claimed");
        Objects.requireNonNull(unaffordable, "unaffordable");
        Objects.requireNonNull(customPermission, "customPermission");
        Objects.requireNonNull(variants, "variants");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(requirementsDisplay, "requirementsDisplay");
        Objects.requireNonNull(claimActions, "claimActions");
        Objects.requireNonNull(denyActions, "denyActions");
        Objects.requireNonNull(schedule, "schedule");
        Objects.requireNonNull(onFull, "onFull");
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("kit cooldown must not be negative: " + cooldown);
        }
        stockLimit = Math.max(0, stockLimit);
        items = List.copyOf(items);
        commands = List.copyOf(commands);
        permissionCooldowns = java.util.Map.copyOf(permissionCooldowns);
        variants = List.copyOf(variants);
        requirements = List.copyOf(requirements);
        claimActions = List.copyOf(claimActions);
        denyActions = List.copyOf(denyActions);
    }

    public static KitDefinitionBuilder builder() {
        return new KitDefinitionBuilder();
    }

    public KitDefinitionBuilder toBuilder() {
        return new KitDefinitionBuilder(this);
    }

    public static KitDefinition repeatable(KitId id, List<KitItem> items, Duration cooldown) {
        return builder().id(id).items(items).cooldown(cooldown).build();
    }

    public KitDefinition withItems(List<KitItem> newItems) {
        Objects.requireNonNull(newItems, "newItems");
        return toBuilder().items(newItems).build();
    }

    public KitDefinition withOneTime(boolean value) {
        return toBuilder().oneTime(value).build();
    }

    public KitDefinition withPermission(boolean value) {
        return toBuilder().permission(value).build();
    }

    public KitDefinition withCooldown(Duration value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().cooldown(value).build();
    }

    public KitDefinition withCost(KitCost value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().cost(value).build();
    }

    public KitDefinition withDisplayName(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder()
                .display(new ItemDisplay(display.material(), value, display.lore()))
                .build();
    }

    public KitDefinition withDisplayMaterial(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder()
                .display(new ItemDisplay(value, display.name(), display.lore()))
                .build();
    }

    public KitDefinition withDisplayLore(List<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder()
                .display(new ItemDisplay(display.material(), display.name(), value))
                .build();
    }

    public KitDefinition withCommands(List<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().commands(value).build();
    }

    public KitDefinition withFirstJoin(boolean value) {
        return toBuilder().firstJoin(value).build();
    }

    public KitDefinition withAutoEquip(boolean value) {
        return toBuilder().autoEquip(value).build();
    }

    public KitDefinition withCategoryId(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().categoryId(value).build();
    }

    public KitDefinition withPreview(boolean value) {
        return toBuilder().preview(value).build();
    }

    public KitDefinition withCloseOnClaim(boolean value) {
        return toBuilder().closeOnClaim(value).build();
    }

    public KitDefinition withCustomPermission(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().customPermission(value).build();
    }

    public KitDefinition withVariants(List<KitVariant> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().variants(value).build();
    }

    public KitDefinition withRequirements(List<KitRequirement> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().requirements(value).build();
    }

    public KitDefinition withClaimActions(List<KitAction> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().claimActions(value).build();
    }

    public KitDefinition withDenyActions(List<KitAction> value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().denyActions(value).build();
    }

    public KitDefinition withSchedule(KitSchedule value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().schedule(value).build();
    }

    public KitDefinition withStockLimit(int value) {
        return toBuilder().stockLimit(Math.max(0, value)).build();
    }

    public KitDefinition withParsePlaceholders(boolean value) {
        return toBuilder().parsePlaceholders(value).build();
    }

    public KitDefinition withOnFull(KitFullPolicy value) {
        Objects.requireNonNull(value, "value");
        return toBuilder().onFull(value).build();
    }

    public KitDefinition withUnlockOnce(boolean value) {
        return toBuilder().unlockOnce(value).build();
    }

    public boolean isOneTime() {
        return oneTime;
    }

    public boolean requiresPermission() {
        return permission;
    }

    public boolean hasCost() {
        return !cost.isFree();
    }

    public boolean hasRequirements() {
        return !requirements.isEmpty();
    }

    public boolean hasClaimActions() {
        return !claimActions.isEmpty();
    }

    public boolean hasDenyActions() {
        return !denyActions.isEmpty();
    }

    public boolean isScheduled() {
        return !schedule.isAlways();
    }

    public boolean isAvailableAt(LocalDateTime now) {
        return schedule.isAvailableAt(now);
    }

    public boolean hasStockLimit() {
        return stockLimit > 0;
    }

    public long cooldownSeconds() {
        return cooldown.toSeconds();
    }
}
