package com.uxplima.uxmessentials.shared.application.module;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public interface FeatureModule {

    ModuleId id();

    String configRoot();

    List<ListenerFactory> listeners();

    List<MigrationSet> migrations();

    boolean enabled(ConfigStore config);

    default LoadCondition loadCondition() {
        return probe -> Optional.empty();
    }

    void start(ModuleContext ctx);

    void stop();
}
