package com.uxplima.uxmessentials.api.bukkit.event.world;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.event.HandlerList;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmWorldSettingChangeEvent extends UxmWorldEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String settingKey;
    private final Optional<String> settingValue;

    public UxmWorldSettingChangeEvent(String worldName, String settingKey, Optional<String> settingValue) {
        super(worldName);
        this.settingKey = Objects.requireNonNull(settingKey, "settingKey");
        this.settingValue = Objects.requireNonNull(settingValue, "settingValue");
    }

    public String getSettingKey() {
        return settingKey;
    }

    public Optional<String> getSettingValue() {
        return settingValue;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
