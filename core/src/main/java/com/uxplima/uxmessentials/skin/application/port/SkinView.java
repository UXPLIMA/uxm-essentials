package com.uxplima.uxmessentials.skin.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface SkinView {

    void apply(PlayerRef who, SkinTexture texture, SkinModel model);
}
