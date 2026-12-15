package com.uxplima.uxmessentials.worlds.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Ambient;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.WaterMob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldProperties;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnimalSpawnListener implements Listener {

    private final WorldRepository repository;

    public AnimalSpawnListener(WorldRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL || !isAnimal(event.getEntity())) {
            return;
        }
        WorldName name;
        try {
            name = WorldName.of(event.getEntity().getWorld().getName());
        } catch (IllegalArgumentException unusableName) {
            return;
        }
        boolean allowed = repository
                .find(name)
                .map(world -> world.settings().get(WorldProperties.SPAWN_ANIMALS))
                .orElse(Boolean.TRUE);
        if (!allowed) {
            event.setCancelled(true);
        }
    }

    private static boolean isAnimal(Entity entity) {
        return entity instanceof Animals || entity instanceof WaterMob || entity instanceof Ambient;
    }
}
