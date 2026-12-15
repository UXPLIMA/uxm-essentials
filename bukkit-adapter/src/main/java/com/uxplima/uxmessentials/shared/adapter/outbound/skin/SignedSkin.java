package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record SignedSkin(SkinTexture texture, boolean slim) {

    public SignedSkin {
        Objects.requireNonNull(texture, "texture");
    }

    public String value() {
        return texture.value();
    }
}
