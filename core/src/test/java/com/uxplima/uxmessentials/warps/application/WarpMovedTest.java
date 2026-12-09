package com.uxplima.uxmessentials.warps.application;

import static com.uxplima.uxmessentials.testing.Fixtures.CLOCK;
import static com.uxplima.uxmessentials.testing.Fixtures.NOW;
import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static com.uxplima.uxmessentials.testing.Fixtures.WORLD;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import com.uxplima.uxmessentials.testing.RecordingNotifier;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.event.WarpCreated;
import com.uxplima.uxmessentials.warps.domain.event.WarpMoved;
import org.junit.jupiter.api.Test;

/** A warp that already exists and is pointed somewhere else tells whoever listens where it went. */
class WarpMovedTest {

    private static final WarpName MARKET = WarpName.of("market");
    private static final Position THERE = Position.of(WORLD, 300, 70, -40);

    private final WarpFakes.Warps warps = new WarpFakes.Warps();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final RecordingEvents events = new RecordingEvents();
    private final SetWarp create =
            new SetWarp(warps, notifier.notifier(), events, CLOCK, WorldBlacklist.none(), Optional.empty());
    private final MoveWarp move =
            new MoveWarp(warps, notifier.notifier(), events, WorldBlacklist.none(), Optional.empty());

    @Test
    void aCreateOnANameAWarpHasMovesIt() {
        warps.put(Warp.create(MARKET, Position.of(WORLD, 10, 64, 20), SAM, NOW));

        create.set(SAM, MARKET, THERE);

        assertThat(events.published()).containsExactly(new WarpMoved(MARKET, SAM, THERE));
    }

    @Test
    void aCreateOnANewNameCreatesIt() {
        create.set(SAM, MARKET, THERE);

        assertThat(events.published()).containsExactly(new WarpCreated(MARKET, SAM, THERE));
    }

    @Test
    void aMoveTellsWhereTheWarpWent() {
        warps.put(Warp.create(MARKET, Position.of(WORLD, 10, 64, 20), SAM, NOW));

        move.move(SAM, MARKET, THERE);

        assertThat(events.published()).containsExactly(new WarpMoved(MARKET, SAM, THERE));
    }

    @Test
    void aMoveOfAWarpThatDoesNotExistTellsNothing() {
        move.move(SAM, MARKET, THERE);

        assertThat(events.published()).isEmpty();
    }
}
