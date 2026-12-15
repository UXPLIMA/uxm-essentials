package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class EventBridgeRegistry {

    private final Map<Class<? extends DomainEvent>, Entry<?>> entries = new LinkedHashMap<>();

    public <E extends DomainEvent> EventBridgeRegistry register(
            Class<E> type, HandlerList handlers, Function<E, ? extends UxmEvent> mapper, Function<E, Region> region) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handlers, "handlers");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(region, "region");
        Entry<?> previous = entries.putIfAbsent(type, new Entry<>(handlers, mapper, region));
        if (previous != null) {
            throw new IllegalStateException(type.getName() + " is already bridged; each fact maps to one event");
        }
        return this;
    }

    @SuppressWarnings("unchecked")
    <E extends DomainEvent> @Nullable Entry<E> lookup(E event) {
        return (Entry<E>) entries.get(event.getClass());
    }

    public Set<Class<? extends DomainEvent>> bridged() {
        return Set.copyOf(entries.keySet());
    }

    record Entry<E extends DomainEvent>(
            HandlerList handlers, Function<E, ? extends UxmEvent> mapper, Function<E, Region> region) {

        boolean hasListeners() {
            return handlers.getRegisteredListeners().length > 0;
        }
    }
}
