package com.uxplima.uxmessentials.homes.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HomeRepository {

    HomeSet load(PlayerRef owner);

    int count(PlayerRef owner);

    Optional<Home> findSlot(PlayerRef owner, HomeSlot slot);

    void save(Home home);

    void deleteSlot(PlayerRef owner, HomeSlot slot);

    void deleteAll(PlayerRef owner);

    default Optional<List<Home>> peek(PlayerRef owner) {
        return Optional.empty();
    }
}
