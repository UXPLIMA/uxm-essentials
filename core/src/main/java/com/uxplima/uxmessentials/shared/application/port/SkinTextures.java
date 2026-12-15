package com.uxplima.uxmessentials.shared.application.port;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface SkinTextures {

    CompletableFuture<Optional<SkinTexture>> byName(String username);

    Optional<SkinTexture> fetchNow(String username);

    default void purge(String username) {}

    static SkinTextures none() {
        return NoSkinTextures.INSTANCE;
    }
}
