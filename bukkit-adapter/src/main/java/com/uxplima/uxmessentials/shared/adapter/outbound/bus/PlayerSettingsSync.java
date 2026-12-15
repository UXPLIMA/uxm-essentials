package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.settings.HeldSettings;
import com.uxplima.uxmessentials.shared.network.PlayerSettingsChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerSettingsSync {

    private PlayerSettingsSync() {}

    public static Consumer<UUID> announcer(BusPublisher bus) {
        Objects.requireNonNull(bus, "bus");
        return player -> bus.publish(new PlayerSettingsChanged(bus.serverId(), player));
    }

    public static void register(RemoteSyncRegistry registry, HeldSettings settings) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(settings, "settings");
        registry.register(message -> {
            if (message instanceof PlayerSettingsChanged changed) {
                settings.refresh(changed.player());
            }
        });
    }
}
