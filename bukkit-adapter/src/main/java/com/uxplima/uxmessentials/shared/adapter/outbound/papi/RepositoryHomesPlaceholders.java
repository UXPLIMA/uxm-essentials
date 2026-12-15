package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.homes.application.HomeQuota;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeLimit;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RepositoryHomesPlaceholders implements HomesPlaceholders {

    private final HomeRepository repository;
    private final HomeQuota quota;

    public RepositoryHomesPlaceholders(HomeRepository repository, HomeQuota quota) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.quota = Objects.requireNonNull(quota, "quota");
    }

    @Override
    public int count(PlayerRef who) {
        return repository.count(Objects.requireNonNull(who, "who"));
    }

    @Override
    public int limit(PlayerRef who) {
        HomeLimit limit = quota.resolve(Objects.requireNonNull(who, "who"));
        return limit.unlimited() ? -1 : limit.cap();
    }

    @Override
    public List<HomeView> list(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return repository.load(who).all().stream()
                .map(RepositoryHomesPlaceholders::view)
                .toList();
    }

    private static HomeView view(Home home) {
        Position position = home.location();
        String name = home.label()
                .map(label -> label.value())
                .orElseGet(() -> Integer.toString(home.slot().displayNumber()));
        return new HomeView(name, position.world().name(), position.blockX(), position.blockY(), position.blockZ());
    }
}
