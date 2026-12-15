package com.uxplima.uxmessentials.vanish.domain;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record VanishState(Map<UUID, VanishLevel> vanished) {

    private static final VanishState EMPTY = new VanishState(Map.of());

    public VanishState {
        Objects.requireNonNull(vanished, "vanished");
        vanished = Map.copyOf(vanished);
    }

    public static VanishState empty() {
        return EMPTY;
    }

    public boolean isVanished(UUID target) {
        Objects.requireNonNull(target, "target");
        return vanished.containsKey(target);
    }

    public Optional<VanishLevel> levelOf(UUID target) {
        Objects.requireNonNull(target, "target");
        return Optional.ofNullable(vanished.get(target));
    }

    public Set<UUID> vanishedIds() {
        return vanished.keySet();
    }

    public VanishState withVanished(UUID target, VanishLevel level) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(level, "level");
        java.util.Map<UUID, VanishLevel> next = new java.util.HashMap<>(vanished);
        next.put(target, level);
        return new VanishState(next);
    }

    public VanishState withoutVanished(UUID target) {
        Objects.requireNonNull(target, "target");
        if (!vanished.containsKey(target)) {
            return this;
        }
        java.util.Map<UUID, VanishLevel> next = new java.util.HashMap<>(vanished);
        next.remove(target);
        return new VanishState(next);
    }

    public boolean canSee(UUID viewer, UUID target, int viewerSeeLevel) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        if (viewer.equals(target)) {
            return true;
        }
        VanishLevel targetUseLevel = vanished.get(target);
        if (targetUseLevel == null) {
            return true;
        }
        return VanishLevels.sees(viewerSeeLevel, targetUseLevel);
    }
}
