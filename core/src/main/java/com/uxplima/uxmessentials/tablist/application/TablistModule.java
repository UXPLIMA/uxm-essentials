package com.uxplima.uxmessentials.tablist.application;

import com.uxplima.uxmessentials.shared.application.module.AbstractHudModule;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TablistModule extends AbstractHudModule {

    private static final ModuleId ID = ModuleId.of("tablist");

    @Override
    public ModuleId id() {
        return ID;
    }
}
