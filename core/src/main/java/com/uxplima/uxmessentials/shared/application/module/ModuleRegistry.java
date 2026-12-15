package com.uxplima.uxmessentials.shared.application.module;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public interface ModuleRegistry {

    ModuleRegistry register(FeatureModule module);

    List<FeatureModule> all();

    Optional<FeatureModule> byId(ModuleId id);

    List<FeatureModule> enabledModules(ConfigStore config);
}
