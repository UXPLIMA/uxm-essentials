package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;

public record FlatLayer(BlockId block, int height) {

    public FlatLayer {
        Objects.requireNonNull(block, "block");
        if (height < 1) {
            throw new IllegalArgumentException("flat layer height must be at least 1: " + height);
        }
    }
}
