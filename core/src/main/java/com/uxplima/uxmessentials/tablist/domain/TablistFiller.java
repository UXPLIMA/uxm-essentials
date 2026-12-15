package com.uxplima.uxmessentials.tablist.domain;

import java.util.Objects;
import java.util.Optional;

public record TablistFiller(int slot, String text, Optional<TablistSkinSource> skin) {

    public TablistFiller {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(skin, "skin");
        if (slot <= 0) {
            throw new IllegalArgumentException("a tablist filler slot must be strictly positive, got " + slot);
        }
    }
}
