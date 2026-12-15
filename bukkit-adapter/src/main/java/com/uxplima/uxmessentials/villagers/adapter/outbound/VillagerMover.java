package com.uxplima.uxmessentials.villagers.adapter.outbound;

import org.bukkit.Location;
import org.bukkit.entity.Villager;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface VillagerMover {

    void moveTo(Villager villager, Location target, double speed);

    void stop(Villager villager);
}
