package com.uxplima.uxmessentials.teleport.application;

import static com.uxplima.uxmessentials.testing.Fixtures.WORLD;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import com.uxplima.uxmessentials.teleport.domain.event.SpawnChanged;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** A spawn a map shows is announced when it changes; the spawns no map shows are not. */
class AnnouncingSpawnDirectoryTest {

    private static final Position HERE = Position.of(WORLD, 10, 64, 20);

    private final Spawns stored = new Spawns();
    private final RecordingEvents events = new RecordingEvents();
    private final SpawnDirectory spawns = new AnnouncingSpawnDirectory(stored, events);

    @Test
    void aWorldSpawnSetIsKeptAndAnnounced() {
        spawns.setDefaultSpawn(WORLD, HERE);

        assertThat(spawns.operatorSpawn(WORLD)).contains(HERE);
        assertThat(events.published()).containsExactly(new SpawnChanged());
    }

    @Test
    void aMainSpawnSetIsKeptAndAnnounced() {
        spawns.setMainSpawn(ServerScope.server("lobby"), HERE);

        assertThat(spawns.mainSpawn(ServerScope.server("lobby"))).contains(HERE);
        assertThat(events.published()).containsExactly(new SpawnChanged());
    }

    @Test
    void aWorldSpawnRemovedIsAnnouncedAndOneThatWasNotSetIsNot() {
        assertThat(spawns.removeDefaultSpawn(WORLD)).isFalse();
        assertThat(events.published()).isEmpty();

        spawns.setDefaultSpawn(WORLD, HERE);
        assertThat(spawns.removeDefaultSpawn(WORLD)).isTrue();

        assertThat(events.published()).containsExactly(new SpawnChanged(), new SpawnChanged());
    }

    @Test
    void aNamedSpawnAndAMirrorAreNotAnnounced() {
        spawns.setNamedSpawn("arena", HERE);
        spawns.setMirror(new SpawnMirror(WORLD.uid(), UUID.fromString("00000000-0000-0000-0000-00000000dddd")));

        assertThat(spawns.namedSpawn("arena")).contains(HERE);
        assertThat(events.published()).isEmpty();
    }

    /** Spawns kept in memory. */
    private static final class Spawns implements SpawnDirectory {
        private final Map<UUID, Position> worlds = new HashMap<>();
        private final Map<String, Position> mains = new HashMap<>();
        private final Map<String, Position> named = new HashMap<>();
        private final Map<UUID, SpawnMirror> mirrors = new HashMap<>();

        private static String key(@Nullable ServerScope scope) {
            return scope == null ? "" : scope.value();
        }

        @Override
        public Optional<Position> defaultSpawn(WorldRef world) {
            return operatorSpawn(world);
        }

        @Override
        public Optional<Position> operatorSpawn(WorldRef world) {
            return Optional.ofNullable(worlds.get(world.uid()));
        }

        @Override
        public Optional<Position> mainSpawn(@Nullable ServerScope scope) {
            return Optional.ofNullable(mains.get(key(scope)));
        }

        @Override
        public Optional<Position> namedSpawn(String name) {
            return Optional.ofNullable(named.get(name));
        }

        @Override
        public Optional<SpawnMirror> mirrorFor(WorldRef world) {
            return Optional.ofNullable(mirrors.get(world.uid()));
        }

        @Override
        public void setDefaultSpawn(WorldRef world, Position position) {
            worlds.put(world.uid(), position);
        }

        @Override
        public void setNamedSpawn(String name, Position position) {
            named.put(name, position);
        }

        @Override
        public void setMainSpawn(@Nullable ServerScope scope, Position position) {
            mains.put(key(scope), position);
        }

        @Override
        public boolean removeDefaultSpawn(WorldRef world) {
            return worlds.remove(world.uid()) != null;
        }

        @Override
        public void setMirror(SpawnMirror mirror) {
            mirrors.put(mirror.sourceWorld(), mirror);
        }
    }
}
