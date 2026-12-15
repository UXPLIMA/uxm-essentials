package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmCancellableEvent;
import com.uxplima.uxmessentials.shared.domain.DomainProposal;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VetoRegistry {

    private final Map<Class<? extends DomainProposal>, Entry<?>> entries = new LinkedHashMap<>();

    public <P extends DomainProposal> VetoRegistry register(
            Class<P> type, HandlerList handlers, Function<P, ? extends UxmCancellableEvent> mapper) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handlers, "handlers");
        Objects.requireNonNull(mapper, "mapper");
        Entry<?> previous = entries.putIfAbsent(type, new Entry<>(handlers, mapper));
        if (previous != null) {
            throw new IllegalStateException(type.getName() + " is already vetoable; each proposal asks one event");
        }
        return this;
    }

    @SuppressWarnings("unchecked")
    <P extends DomainProposal> @Nullable Entry<P> lookup(P proposal) {
        return (Entry<P>) entries.get(proposal.getClass());
    }

    public Set<Class<? extends DomainProposal>> vetoable() {
        return Set.copyOf(entries.keySet());
    }

    record Entry<P extends DomainProposal>(HandlerList handlers, Function<P, ? extends UxmCancellableEvent> mapper) {

        boolean hasListeners() {
            return handlers.getRegisteredListeners().length > 0;
        }
    }
}
