package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitEventBridge implements Consumer<DomainEvent> {

    private final EventBridgeRegistry registry;
    private final Scheduler scheduler;
    private final PluginManager plugins;
    private final Logger log;

    public BukkitEventBridge(EventBridgeRegistry registry, Scheduler scheduler, PluginManager plugins, Logger log) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.plugins = Objects.requireNonNull(plugins, "plugins");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void accept(DomainEvent fact) {
        Objects.requireNonNull(fact, "fact");
        EventBridgeRegistry.Entry<DomainEvent> entry = registry.lookup(fact);
        if (entry == null || !entry.hasListeners()) {
            return;
        }
        UxmEvent event;
        try {
            event = entry.mapper().apply(fact);
        } catch (RuntimeException failure) {
            log.error("could not map " + fact.getClass().getSimpleName() + " to its api event", failure);
            return;
        }
        entry.region().apply(fact).schedule(scheduler, () -> plugins.callEvent(event));
    }
}
