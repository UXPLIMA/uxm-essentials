package com.uxplima.uxmessentials.teleport.application;

import static com.uxplima.uxmessentials.testing.Fixtures.ALEX;
import static com.uxplima.uxmessentials.testing.Fixtures.CLOCK;
import static com.uxplima.uxmessentials.testing.Fixtures.WORLD;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.BackLocationStore;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import com.uxplima.uxmessentials.teleport.domain.BackLocation;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import com.uxplima.uxmessentials.testing.ClockCooldowns;
import com.uxplima.uxmessentials.testing.Fixtures;
import com.uxplima.uxmessentials.testing.ManualWarmups;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import com.uxplima.uxmessentials.testing.RecordingNotifier;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * The line {@code /spawn} and {@code /back} send is the arrival's: it is read once the player stands at the
 * destination, and never for a teleport that a cooldown refused, a move cancelled or that is still counting down.
 */
class ArrivalLineTest {

    private static final Position SPAWN = Fixtures.at(0, 64, 0);
    private static final Position BEFORE = Fixtures.at(250, 70, -30);
    private static final String SPAWN_LINE = "teleport.spawn.teleported";
    private static final String BACK_LINE = "teleport.back.returned";

    private final ManualWarmups warmups = new ManualWarmups();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final TeleportEngine engine = new TeleportEngine(
            new ClockCooldowns(CLOCK),
            warmups,
            (who, destination, kind) -> {},
            notifier.notifier(),
            new RecordingEvents(),
            new TeleportSettings(new Defaults()),
            who -> false);
    private final ResolveSpawn spawns = new ResolveSpawn(
            new OneSpawn(), new NoWorlds(), engine, notifier.notifier(), new LocalServer("s", List.of()), null);
    private final CaptureBack back =
            new CaptureBack(new Backs(), engine, notifier.notifier(), new RecordingEvents(), CLOCK);

    @Test
    void spawnSaysNothingUntilThePlayerLands() {
        spawns.toDefaultSpawn(ALEX, WORLD);
        assertThat(notifier.keys()).as("the warmup is still counting").doesNotContain(SPAWN_LINE);

        warmups.finish(ALEX);

        assertThat(notifier.keys()).containsOnlyOnce(SPAWN_LINE);
    }

    @Test
    void aMoveThatCancelsTheSpawnWarmupSendsNoArrival() {
        spawns.toDefaultSpawn(ALEX, WORLD);

        warmups.move(ALEX);

        assertThat(notifier.keys()).doesNotContain(SPAWN_LINE);
    }

    @Test
    void aSpawnRefusedByTheCooldownSaysOnlyHowLongToWait() {
        spawns.toDefaultSpawn(ALEX, WORLD);
        warmups.finish(ALEX);
        int before = notifier.keys().size();

        assertThat(spawns.toDefaultSpawn(ALEX, WORLD).isErr()).isTrue();

        assertThat(notifier.keys()).hasSizeGreaterThan(before).containsOnlyOnce(SPAWN_LINE);
    }

    @Test
    void backSaysItReturnedOnlyOnceThePlayerLands() {
        back.captureBeforeTeleport(ALEX, BEFORE);

        back.back(ALEX, true, 0);
        assertThat(notifier.keys()).doesNotContain(BACK_LINE);
        warmups.finish(ALEX);

        assertThat(notifier.keys()).containsOnlyOnce(BACK_LINE);
    }

    @Test
    void aCancelledBackSendsNoReturnLine() {
        back.captureBeforeTeleport(ALEX, BEFORE);

        back.back(ALEX, true, 0);
        warmups.move(ALEX);

        assertThat(notifier.keys()).doesNotContain(BACK_LINE);
    }

    /** One operator spawn in every world. */
    private static final class OneSpawn implements SpawnDirectory {
        @Override
        public Optional<Position> defaultSpawn(WorldRef world) {
            return Optional.of(SPAWN);
        }

        @Override
        public Optional<Position> operatorSpawn(WorldRef world) {
            return Optional.empty();
        }

        @Override
        public Optional<Position> mainSpawn(@Nullable ServerScope scope) {
            return Optional.empty();
        }

        @Override
        public Optional<Position> namedSpawn(String name) {
            return Optional.empty();
        }

        @Override
        public Optional<SpawnMirror> mirrorFor(WorldRef world) {
            return Optional.empty();
        }

        @Override
        public void setDefaultSpawn(WorldRef world, Position position) {}

        @Override
        public void setNamedSpawn(String name, Position position) {}

        @Override
        public void setMainSpawn(@Nullable ServerScope scope, Position position) {}

        @Override
        public boolean removeDefaultSpawn(WorldRef world) {
            return false;
        }

        @Override
        public void setMirror(SpawnMirror mirror) {}
    }

    private static final class Backs implements BackLocationStore {
        private final Map<UUID, BackLocation> held = new HashMap<>();

        @Override
        public void capture(PlayerRef who, BackLocation location) {
            held.put(who.uuid(), location);
        }

        @Override
        public Optional<BackLocation> current(PlayerRef who) {
            return Optional.ofNullable(held.get(who.uuid()));
        }

        @Override
        public void clear(PlayerRef who) {
            held.remove(who.uuid());
        }
    }

    private static final class NoWorlds implements WorldLookup {
        @Override
        public Optional<WorldRef> findByName(String name) {
            return Optional.empty();
        }

        @Override
        public Optional<WorldRef> findByUid(UUID uid) {
            return Optional.empty();
        }
    }

    /** Teleport settings at their defaults: a 3s warmup and a 5s cooldown. */
    private static final class Defaults implements ConfigStore {
        @Override
        public boolean getBoolean(String path, boolean fallback) {
            return fallback;
        }

        @Override
        public String getString(String path, String fallback) {
            return fallback;
        }

        @Override
        public int getInt(String path, int fallback) {
            return fallback;
        }
    }
}
