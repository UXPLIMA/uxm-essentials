package com.uxplima.uxmessentials.vanish.application.port;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishState;

public interface VanishStore {

    boolean isVanished(UUID who);

    void vanish(UUID who, VanishLevel level);

    void reveal(UUID who);

    Optional<VanishLevel> levelOf(UUID who);

    Set<UUID> vanished();

    VanishState snapshot();
}
