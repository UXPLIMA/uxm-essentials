package com.uxplima.uxmessentials.survival.adapter.outbound;

import java.util.Objects;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcSurvivalToggles {

    private static final NamespacedKey TREE_FELLER = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_treefeller"), "survival_treefeller key");
    private static final NamespacedKey VEINMINER = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_veinminer"), "survival_veinminer key");
    private static final NamespacedKey FARM_PROTECT = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_farmprotect"), "survival_farmprotect key");
    private static final NamespacedKey AUTO_PICKUP = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_autopickup"), "survival_autopickup key");
    private static final NamespacedKey AUTO_SMELT = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_autosmelt"), "survival_autosmelt key");
    private static final NamespacedKey AUTO_SELL = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_autosell"), "survival_autosell key");
    private static final NamespacedKey AUTO_TOOL = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:survival_autotool"), "survival_autotool key");

    public boolean treeFellerActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), TREE_FELLER, defaultOn);
    }

    public boolean veinminerActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), VEINMINER, defaultOn);
    }

    public boolean toggleTreeFeller(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !treeFellerActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), TREE_FELLER, nowActive);
        return nowActive;
    }

    public boolean toggleVeinminer(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !veinminerActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), VEINMINER, nowActive);
        return nowActive;
    }

    public boolean farmProtectActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), FARM_PROTECT, defaultOn);
    }

    public boolean toggleFarmProtect(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !farmProtectActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), FARM_PROTECT, nowActive);
        return nowActive;
    }

    public boolean autoPickupActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), AUTO_PICKUP, defaultOn);
    }

    public boolean toggleAutoPickup(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !autoPickupActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), AUTO_PICKUP, nowActive);
        return nowActive;
    }

    public boolean autoSmeltActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), AUTO_SMELT, defaultOn);
    }

    public boolean toggleAutoSmelt(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !autoSmeltActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), AUTO_SMELT, nowActive);
        return nowActive;
    }

    public boolean autoSellActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), AUTO_SELL, defaultOn);
    }

    public boolean toggleAutoSell(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !autoSellActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), AUTO_SELL, nowActive);
        return nowActive;
    }

    public boolean autoToolActive(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        return PdcFlag.getOrDefault(player.getPersistentDataContainer(), AUTO_TOOL, defaultOn);
    }

    public boolean toggleAutoTool(Player player, boolean defaultOn) {
        Objects.requireNonNull(player, "player");
        boolean nowActive = !autoToolActive(player, defaultOn);
        PdcFlag.set(player.getPersistentDataContainer(), AUTO_TOOL, nowActive);
        return nowActive;
    }
}
