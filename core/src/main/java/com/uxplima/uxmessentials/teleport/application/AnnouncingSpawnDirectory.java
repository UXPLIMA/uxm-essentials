package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import com.uxplima.uxmessentials.teleport.domain.event.SpawnChanged;
import org.jspecify.annotations.Nullable;

/**
 * A {@link SpawnDirectory} that says when a world spawn or the main spawn changed. Every call goes to the directory
 * it wraps; a world or main spawn set, and a world spawn removed, then publishes {@link SpawnChanged}, so a web map
 * shows the new spawn without a restart. Named spawns and mirrors are not drawn anywhere and stay quiet.
 */
public final class AnnouncingSpawnDirectory implements SpawnDirectory {

    private final SpawnDirectory spawns;
    private final DomainEventPublisher events;

    public AnnouncingSpawnDirectory(SpawnDirectory spawns, DomainEventPublisher events) {
        this.spawns = Objects.requireNonNull(spawns, "spawns");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public Optional<Position> defaultSpawn(WorldRef world) {
        return spawns.defaultSpawn(world);
    }

    @Override
    public Optional<Position> operatorSpawn(WorldRef world) {
        return spawns.operatorSpawn(world);
    }

    @Override
    public Optional<Position> mainSpawn(@Nullable ServerScope scope) {
        return spawns.mainSpawn(scope);
    }

    @Override
    public Optional<Position> namedSpawn(String name) {
        return spawns.namedSpawn(name);
    }

    @Override
    public Optional<SpawnMirror> mirrorFor(WorldRef world) {
        return spawns.mirrorFor(world);
    }

    @Override
    public void setDefaultSpawn(WorldRef world, Position position) {
        spawns.setDefaultSpawn(world, position);
        events.publish(new SpawnChanged());
    }

    @Override
    public void setNamedSpawn(String name, Position position) {
        spawns.setNamedSpawn(name, position);
    }

    @Override
    public void setMainSpawn(@Nullable ServerScope scope, Position position) {
        spawns.setMainSpawn(scope, position);
        events.publish(new SpawnChanged());
    }

    @Override
    public boolean removeDefaultSpawn(WorldRef world) {
        boolean removed = spawns.removeDefaultSpawn(world);
        if (removed) {
            events.publish(new SpawnChanged());
        }
        return removed;
    }

    @Override
    public void setMirror(SpawnMirror mirror) {
        spawns.setMirror(mirror);
    }
}
