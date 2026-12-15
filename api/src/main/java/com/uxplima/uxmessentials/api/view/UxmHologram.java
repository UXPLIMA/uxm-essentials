package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmHologram(
        String name,
        UxmLocation location,
        UxmHologramType type,
        List<String> lines,
        Optional<String> content,
        Optional<String> linkedNpc,
        Optional<String> clickCommand,
        int actions,
        int pages,
        int refreshIntervalTicks,
        Instant createdAt) {

    public UxmHologram {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(type, "type");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(linkedNpc, "linkedNpc");
        Objects.requireNonNull(clickCommand, "clickCommand");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public boolean refreshes() {
        return refreshIntervalTicks > 0;
    }
}
