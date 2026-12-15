package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXWarp(String name, EssXLocation location) {

    public EssXWarp {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
    }
}
