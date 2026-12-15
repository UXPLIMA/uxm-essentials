package com.uxplima.uxmessentials.persistence.settings;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.PlayerSwitchStore;

public final class SettingsStores {

    private SettingsStores() {}

    public static PlayerSwitchStore switches(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerSwitchStore(persistence.dsl());
    }
}
