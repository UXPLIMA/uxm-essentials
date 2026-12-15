package com.uxplima.uxmessentials.itemworld.application;

import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public final class ItemworldConfig {

    private final ConfigStore config;

    private ItemworldConfig(ConfigStore config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public static ItemworldConfig from(ConfigStore config) {
        return new ItemworldConfig(config);
    }

    public boolean groupEnabled(SubFeatureGroup group) {
        Objects.requireNonNull(group, "group");
        return config.getBoolean("groups." + group.configKey() + ".enabled", true);
    }

    public boolean itemEditEnabled() {
        return config.getBoolean("item-edit.enabled", true);
    }

    public boolean itemEditAllowOverMaxEnchants() {
        return config.getBoolean("item-edit.allow-over-max-enchants", false);
    }

    public boolean shulkersEnabled() {
        return config.getBoolean("shulkers.enabled", true);
    }

    public boolean shulkersRequireSneak() {
        return config.getBoolean("shulkers.require-sneak", true);
    }

    public boolean commandDisabled(String literal) {
        Objects.requireNonNull(literal, "literal");
        return config.getBoolean("commands." + literal + ".disabled", false);
    }

    public boolean commandEnabled(SubFeatureGroup group, String literal) {
        return groupEnabled(group) && !commandDisabled(literal);
    }

    public int giveCap() {
        return config.getInt("give-cap", com.uxplima.uxmessentials.itemworld.domain.AmountSpec.DEFAULT_CAP);
    }

    public int moreCap() {
        return config.getInt("more-cap", giveCap());
    }

    public int maxEnchantLevel() {
        return config.getInt(
                "max-enchant-level", com.uxplima.uxmessentials.itemworld.domain.EnchantSpec.DEFAULT_MAX_LEVEL);
    }

    public int spawnMobCap() {
        return config.getInt("spawnmob-cap", com.uxplima.uxmessentials.itemworld.domain.MobSpec.DEFAULT_CAP);
    }

    public int purgeMaxRadius() {
        return config.getInt(
                "purge-max-radius", com.uxplima.uxmessentials.itemworld.domain.PurgeSelection.DEFAULT_MAX_RADIUS);
    }

    public int giveAuditThreshold() {
        return config.getInt("give-audit-threshold", 64);
    }

    public boolean auditEnabled(String event) {
        Objects.requireNonNull(event, "event");
        return config.getBoolean("audit." + event, true);
    }
}
