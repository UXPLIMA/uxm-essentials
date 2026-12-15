package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Optional;

public interface PlayerFacts {

    Optional<String> group();

    boolean hasPermission(String node);
}
