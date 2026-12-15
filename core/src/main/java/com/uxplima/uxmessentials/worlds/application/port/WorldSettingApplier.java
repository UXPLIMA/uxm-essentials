package com.uxplima.uxmessentials.worlds.application.port;

import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldSettings;

public interface WorldSettingApplier {

    void apply(WorldName name, WorldSettings settings);
}
