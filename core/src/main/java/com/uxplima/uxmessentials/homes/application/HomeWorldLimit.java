package com.uxplima.uxmessentials.homes.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeLimit;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

final class HomeWorldLimit {

    private final HomeQuota quota;
    private final Notifier notifier;

    HomeWorldLimit(HomeQuota quota, Notifier notifier) {
        this.quota = Objects.requireNonNull(quota, "quota");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    boolean admits(HomeSet set, HomeSlot slot, WorldRef world) {
        Optional<HomeLimit> limit = quota.inWorld(set.owner(), world);
        if (limit.isEmpty() || !limit.get().isReachedAt(othersIn(set, slot, world))) {
            return true;
        }
        notifier.send(
                set.owner(),
                HomesMessageKey.HOME_WORLD_LIMIT_REACHED,
                Map.of("limit", Integer.toString(limit.get().cap()), "world", world.name()));
        return false;
    }

    private static int othersIn(HomeSet set, HomeSlot slot, WorldRef world) {
        return Math.toIntExact(set.all().stream()
                .filter(home -> !home.slot().equals(slot))
                .map(Home::location)
                .filter(at -> at.world().equals(world))
                .count());
    }
}
