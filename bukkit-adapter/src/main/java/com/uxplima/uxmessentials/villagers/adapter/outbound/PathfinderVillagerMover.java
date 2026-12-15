package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.entity.Villager;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PathfinderVillagerMover implements VillagerMover {

    @Override
    public void moveTo(Villager villager, Location target, double speed) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(target, "target");
        villager.getPathfinder().moveTo(target, speed);
    }

    @Override
    public void stop(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        villager.getPathfinder().stopPathfinding();
    }
}
