package com.uxplima.uxmessentials.homes.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListHomes {

    private final HomeRepository repository;

    public ListHomes(HomeRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public List<Home> homesOf(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return repository.load(owner).all();
    }
}
