package com.uxplima.uxmessentials.npc.domain;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record NpcSkin(String texture, @Nullable String signature, boolean slim) {

    public NpcSkin {
        Objects.requireNonNull(texture, "texture");
        if (texture.isBlank()) {
            throw new IllegalArgumentException("npc skin texture must not be blank");
        }
    }

    public NpcSkin(String texture, @Nullable String signature) {
        this(texture, signature, false);
    }

    public static NpcSkin unsigned(String texture) {
        return new NpcSkin(texture, null, false);
    }

    public NpcSkin withSlim(boolean newSlim) {
        return new NpcSkin(texture, signature, newSlim);
    }
}
