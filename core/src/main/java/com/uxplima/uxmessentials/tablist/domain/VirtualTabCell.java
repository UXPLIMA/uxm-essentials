package com.uxplima.uxmessentials.tablist.domain;

import java.util.Objects;

public record VirtualTabCell<T>(int slot, Content<T> content) {

    public VirtualTabCell {
        if (slot <= 0) {
            throw new IllegalArgumentException("a virtual tab cell slot must be positive, got " + slot);
        }
        Objects.requireNonNull(content, "content");
    }

    public sealed interface Content<T> permits Empty, Fixed, Player {}

    public record Empty<T>() implements Content<T> {}

    public record Fixed<T>(TablistFiller filler) implements Content<T> {
        public Fixed {
            Objects.requireNonNull(filler, "filler");
        }
    }

    public record Player<T>(String groupId, T occupant) implements Content<T> {
        public Player {
            Objects.requireNonNull(groupId, "groupId");
            Objects.requireNonNull(occupant, "occupant");
        }
    }
}
