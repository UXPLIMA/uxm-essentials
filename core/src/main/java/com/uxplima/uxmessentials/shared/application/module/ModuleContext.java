package com.uxplima.uxmessentials.shared.application.module;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record ModuleContext(ModuleId moduleId, ConfigStore config, KernelPorts kernel) {

    public ModuleContext {
        Objects.requireNonNull(moduleId, "moduleId");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(kernel, "kernel");
    }
}
