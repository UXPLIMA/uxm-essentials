package com.uxplima.uxmessentials.worlds.application.port;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

@FunctionalInterface
public interface WorldClaims {

    boolean claim(WorldName name);
}
