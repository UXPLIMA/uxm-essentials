package com.uxplima.uxmessentials.skin.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PurgeSkinCache {

    private final SkinTextures textures;

    public PurgeSkinCache(SkinTextures textures) {
        this.textures = Objects.requireNonNull(textures, "textures");
    }

    public void purge(String username) {
        Objects.requireNonNull(username, "username");
        textures.purge(username);
    }
}
