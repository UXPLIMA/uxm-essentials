package com.uxplima.uxmessentials.vaults.adapter;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.bukkit.Material;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultSelectorMenu.VaultSelectorSettings;
import com.uxplima.uxmessentials.vaults.application.VaultChargeSettings;
import com.uxplima.uxmessentials.vaults.domain.VaultItemPolicy;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultSettings {

    private static final int DEFAULT_AMOUNT = 1;
    private static final int DEFAULT_SIZE = 6;
    private static final int DEFAULT_SELECTOR_ROWS = 3;
    private static final int DEFAULT_MAX_NAME_LENGTH = 32;
    private static final int DOMAIN_NAME_CEILING = 256;
    private static final int DEFAULT_CLEANUP_INACTIVE_DAYS = 30;
    private static final int DEFAULT_CLEANUP_INTERVAL_HOURS = 24;
    private static final Material DEFAULT_OWNED_ICON = Material.CHEST;
    private static final Material DEFAULT_LOCKED_ICON = Material.GRAY_STAINED_GLASS_PANE;

    private final int defaultAmount;
    private final int defaultSize;
    private final boolean economyEnabled;
    private final VaultChargeSettings chargeSettings;
    private final VaultItemPolicy itemPolicy;
    private final boolean selectorEnabled;
    private final VaultSelectorSettings selectorSettings;
    private final int maxNameLength;
    private final boolean allowCustomIcon;
    private final boolean cleanupEnabled;
    private final Duration cleanupInactive;
    private final Duration cleanupInterval;
    private final String openSound;

    public VaultSettings(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        this.defaultAmount = Math.max(0, config.getInt("default-amount", DEFAULT_AMOUNT));
        this.defaultSize = clampSize(config.getInt("default-size", DEFAULT_SIZE));
        this.economyEnabled = config.getBoolean("economy.enabled", false);
        this.chargeSettings = VaultChargeSettings.of(
                config.getDouble("economy.cost-to-create", 0),
                config.getDouble("economy.cost-to-open", 0),
                config.getDouble("economy.refund-on-delete", 0));
        this.itemPolicy = new VaultItemPolicy(Set.copyOf(config.getStringList("blacklist-materials", List.of())));
        this.selectorEnabled = config.getBoolean("selector.enabled", true);
        this.selectorSettings = parseSelector(config);
        this.maxNameLength = Math.max(
                1, Math.min(DOMAIN_NAME_CEILING, config.getInt("appearance.max-name-length", DEFAULT_MAX_NAME_LENGTH)));
        this.allowCustomIcon = config.getBoolean("appearance.allow-custom-icon", true);
        this.cleanupEnabled = config.getBoolean("cleanup.enabled", false);
        this.cleanupInactive =
                Duration.ofDays(Math.max(1, config.getInt("cleanup.inactive-days", DEFAULT_CLEANUP_INACTIVE_DAYS)));
        this.cleanupInterval =
                Duration.ofHours(Math.max(1, config.getInt("cleanup.interval-hours", DEFAULT_CLEANUP_INTERVAL_HOURS)));
        this.openSound = config.getString("open-sound", "").trim();
    }

    public int defaultAmount() {
        return defaultAmount;
    }

    public int defaultSize() {
        return defaultSize;
    }

    public boolean economyEnabled() {
        return economyEnabled;
    }

    public VaultChargeSettings chargeSettings() {
        return chargeSettings;
    }

    public VaultItemPolicy itemPolicy() {
        return itemPolicy;
    }

    public boolean selectorEnabled() {
        return selectorEnabled;
    }

    public VaultSelectorSettings selectorSettings() {
        return selectorSettings;
    }

    public int maxNameLength() {
        return maxNameLength;
    }

    public boolean allowCustomIcon() {
        return allowCustomIcon;
    }

    public boolean cleanupEnabled() {
        return cleanupEnabled;
    }

    public Duration cleanupInactive() {
        return cleanupInactive;
    }

    public Duration cleanupInterval() {
        return cleanupInterval;
    }

    public String openSound() {
        return openSound;
    }

    private VaultSelectorSettings parseSelector(ConfigStore config) {
        int rows = clampRows(config.getInt("selector.rows", DEFAULT_SELECTOR_ROWS));
        boolean showLocked = config.getBoolean("selector.show-locked", true);
        Material owned = icon(config.getString("selector.owned-icon", ""), DEFAULT_OWNED_ICON);
        Material locked = icon(config.getString("selector.locked-icon", ""), DEFAULT_LOCKED_ICON);
        int bottomRow = (rows - 1) * 9;
        GuiLayout layout = new GuiLayout(rows, owned, Material.ARROW, bottomRow + 3, bottomRow + 5, List.of());
        return new VaultSelectorSettings(layout, owned, locked, showLocked);
    }

    private static Material icon(String name, Material fallback) {
        if (name.isBlank()) {
            return fallback;
        }
        Material parsed = Material.matchMaterial(name);
        return parsed != null && !parsed.isAir() ? parsed : fallback;
    }

    private static int clampSize(int rows) {
        return Math.max(VaultSize.MIN_ROWS, Math.min(VaultSize.MAX_ROWS, rows));
    }

    private static int clampRows(int rows) {
        return Math.max(1, Math.min(6, rows));
    }
}
