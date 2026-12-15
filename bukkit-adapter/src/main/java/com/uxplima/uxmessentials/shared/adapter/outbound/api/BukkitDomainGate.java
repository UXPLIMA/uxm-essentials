package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Objects;

import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.api.bukkit.event.UxmCancellableEvent;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.DomainProposal;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitDomainGate implements DomainGate {

    private final VetoRegistry registry;
    private final PluginManager plugins;
    private final Logger log;

    public BukkitDomainGate(VetoRegistry registry, PluginManager plugins, Logger log) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.plugins = Objects.requireNonNull(plugins, "plugins");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean allows(DomainProposal proposal) {
        Objects.requireNonNull(proposal, "proposal");
        VetoRegistry.Entry<DomainProposal> entry = registry.lookup(proposal);
        if (entry == null || !entry.hasListeners()) {
            return true;
        }
        UxmCancellableEvent event;
        try {
            event = entry.mapper().apply(proposal);
        } catch (RuntimeException failure) {
            log.error("could not map " + proposal.getClass().getSimpleName() + " to its api event", failure);
            return true;
        }
        try {
            plugins.callEvent(event);
        } catch (RuntimeException failure) {
            log.error(
                    "a listener failed while being asked about "
                            + proposal.getClass().getSimpleName(),
                    failure);
            return true;
        }
        return !event.isCancelled();
    }
}
