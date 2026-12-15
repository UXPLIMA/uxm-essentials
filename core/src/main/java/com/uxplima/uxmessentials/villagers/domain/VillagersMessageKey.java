package com.uxplima.uxmessentials.villagers.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum VillagersMessageKey implements MessageKey {
    VILLAGERS_TRADES_DISABLED("villagers.trades-disabled"),

    VILLAGERS_USAGE("villagers.usage"),
    VILLAGERS_NONE_ENABLED("villagers.none-enabled"),

    VILLAGERS_MANAGER_NO_TARGET("villagers.manager.no-target"),

    VILLAGERS_MANAGER_TITLE("villagers.manager.title"),

    VILLAGERS_MANAGER_TRADING_ENABLED("villagers.manager.trading-enabled"),
    VILLAGERS_MANAGER_TRADING_ENABLED_LORE("villagers.manager.trading-enabled-lore"),

    VILLAGERS_MANAGER_TRADING_DISABLED("villagers.manager.trading-disabled"),
    VILLAGERS_MANAGER_TRADING_DISABLED_LORE("villagers.manager.trading-disabled-lore"),

    VILLAGERS_MANAGER_REMOVE("villagers.manager.remove"),
    VILLAGERS_MANAGER_REMOVE_LORE("villagers.manager.remove-lore"),

    VILLAGERS_MANAGER_HELP("villagers.manager.help"),
    VILLAGERS_MANAGER_HELP_LORE("villagers.manager.help-lore"),

    VILLAGERS_MANAGER_HUB_TILE("villagers.manager.hub-tile"),

    VILLAGERS_PROTECT_NO_TARGET("villagers.protect.no-target"),

    VILLAGERS_PROTECT_ENABLED("villagers.protect.enabled"),

    VILLAGERS_PROTECT_DISABLED("villagers.protect.disabled"),

    VILLAGERS_BUCKET_NAME("villagers.bucket.name"),

    VILLAGERS_FOLLOW_NO_TARGET("villagers.follow.no-target"),

    VILLAGERS_FOLLOW_STARTED("villagers.follow.started"),

    VILLAGERS_FOLLOW_STOPPED("villagers.follow.stopped");

    private final String key;

    VillagersMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
