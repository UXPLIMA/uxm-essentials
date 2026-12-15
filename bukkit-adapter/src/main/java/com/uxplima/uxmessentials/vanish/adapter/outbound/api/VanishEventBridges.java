package com.uxplima.uxmessentials.vanish.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.api.bukkit.event.vanish.UxmVanishToggleEvent;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridgeRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.Region;
import com.uxplima.uxmessentials.vanish.domain.event.VanishToggled;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishEventBridges {

    private VanishEventBridges() {}

    public static void register(EventBridgeRegistry registry) {
        Objects.requireNonNull(registry, "registry");
        registry.register(
                VanishToggled.class,
                UxmVanishToggleEvent.getHandlerList(),
                fact -> new UxmVanishToggleEvent(
                        fact.player().uuid(),
                        fact.player().name(),
                        fact.vanished(),
                        fact.level().level()),
                fact -> Region.entity(fact.player()));
    }
}
