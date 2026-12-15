package com.uxplima.uxmessentials.worlds.application.port;

import java.util.List;
import java.util.Optional;

public interface GameRuleCatalog {

    enum GameRuleType {
        BOOLEAN,
        INTEGER
    }

    Optional<GameRuleType> typeOf(String name);

    List<String> names();
}
