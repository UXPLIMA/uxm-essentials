package com.uxplima.uxmessentials.nametags.application;

import com.uxplima.uxmessentials.shared.application.module.AbstractHudModule;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NametagsModule extends AbstractHudModule {

    private static final ModuleId ID = ModuleId.of("nametags");

    @Override
    public ModuleId id() {
        return ID;
    }
}
