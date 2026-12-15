package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXKit(String name, long delaySeconds, List<String> items) {

    public EssXKit {
        Objects.requireNonNull(name, "name");
        items = List.copyOf(Objects.requireNonNull(items, "items"));
    }
}
