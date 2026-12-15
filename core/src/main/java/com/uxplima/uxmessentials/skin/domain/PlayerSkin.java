package com.uxplima.uxmessentials.skin.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PlayerSkin(PlayerRef owner, SkinSource source, SkinTexture texture, SkinModel model, Instant appliedAt) {

    public PlayerSkin {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(texture, "texture");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(appliedAt, "appliedAt");
    }
}
