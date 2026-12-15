package com.uxplima.uxmessentials.skin.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface SkinUploads {

    Optional<SkinTexture> fromUrl(String url, SkinModel model);

    Optional<SkinTexture> fromFile(String fileName, SkinModel model);
}
