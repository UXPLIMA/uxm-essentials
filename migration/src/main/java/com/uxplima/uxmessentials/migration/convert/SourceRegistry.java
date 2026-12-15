package com.uxplima.uxmessentials.migration.convert;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SourceRegistry {

    private final Map<SourceId, Convert> sources;

    public SourceRegistry(List<Convert> built) {
        Objects.requireNonNull(built, "built");
        Map<SourceId, Convert> byId = new LinkedHashMap<>();
        for (Convert source : built) {
            if (byId.putIfAbsent(source.id(), source) != null) {
                throw new IllegalArgumentException("duplicate source id: " + source.id());
            }
        }
        this.sources = Map.copyOf(byId);
    }

    public Optional<Convert> resolve(SourceId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(sources.get(id));
    }

    public List<SourceDescriptor> describeAll() {
        return sources.values().stream().map(Convert::describe).toList();
    }

    public List<SourceId> builtIds() {
        return List.copyOf(sources.keySet());
    }
}
