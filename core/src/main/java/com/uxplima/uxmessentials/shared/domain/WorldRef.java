package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.UUID;

public record WorldRef(UUID uid, String name) {

    public WorldRef {
        Objects.requireNonNull(uid, "uid");
        Objects.requireNonNull(name, "name");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WorldRef ref && uid.equals(ref.uid);
    }

    @Override
    public int hashCode() {
        return uid.hashCode();
    }
}
