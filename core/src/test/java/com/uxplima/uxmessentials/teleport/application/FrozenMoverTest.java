package com.uxplima.uxmessentials.teleport.application;

import static com.uxplima.uxmessentials.testing.Fixtures.ALEX;
import static com.uxplima.uxmessentials.testing.Fixtures.NOW;
import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.testing.ClockCooldowns;
import com.uxplima.uxmessentials.testing.Fixtures;
import com.uxplima.uxmessentials.testing.MutableClock;
import com.uxplima.uxmessentials.testing.RecordingEvents;
import com.uxplima.uxmessentials.testing.RecordingNotifier;
import org.junit.jupiter.api.Test;

/**
 * A player staff froze stays on their block: every teleport they start themselves is refused with a line saying why,
 * as a jailed player's is, and nothing starts counting down. Once unfrozen they teleport as before.
 */
class FrozenMoverTest {

    private static final Position SPAWN = Fixtures.at(0, 64, 0);
    private static final String FROZEN_LINE = "teleport.frozen";

    private final MutableClock clock = new MutableClock(NOW);
    private boolean frozen = true;
    private final JailGate gate = new JailGate() {
        @Override
        public boolean isJailed(PlayerRef who) {
            return false;
        }

        @Override
        public boolean isFrozen(PlayerRef who) {
            return frozen && who.equals(ALEX);
        }
    };
    private final TeleportFakes.Requests requests = new TeleportFakes.Requests();
    private final TeleportFakes.HeldWarmups warmups = new TeleportFakes.HeldWarmups();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final RecordingEvents events = new RecordingEvents();
    private final TeleportSettings settings =
            new TeleportSettings(TeleportFakes.Config.of("request-ttl-seconds", "60", "default-cooldown", "30"));
    private final TeleportEngine engine = new TeleportEngine(
            new ClockCooldowns(clock),
            warmups,
            new TeleportFakes.Hops(),
            notifier.notifier(),
            events,
            settings,
            gate,
            who -> false);
    private final RequestTeleport request = new RequestTeleport(
            requests, new TeleportFakes.Flags(), notifier.notifier(), events, settings, gate, engine, clock);

    @Test
    void aFrozenPlayersOwnTeleportIsRefusedAndSaysWhy() {
        var started = engine.launch(ALEX, Destination.at(SPAWN), TeleportKind.SPAWN);

        assertThat(started.isErr()).isTrue();
        assertThat(started.errorOrThrow()).isEqualTo(TeleportError.FROZEN);
        assertThat(notifier.sent()).contains(new RecordingNotifier.Sent(ALEX, FROZEN_LINE, Map.of()));
        assertThat(warmups.pending()).as("nothing counts down").isZero();
    }

    @Test
    void aFrozenPlayerCannotAskToBeTeleported() {
        var opened = request.request(ALEX, SAM, RequestDirection.TO_TARGET);

        assertThat(opened.isErr()).isTrue();
        assertThat(requests.all()).isEmpty();
        assertThat(notifier.keys()).contains(FROZEN_LINE);
    }

    @Test
    void onceUnfrozenThePlayerTeleportsAgain() {
        engine.launch(ALEX, Destination.at(SPAWN), TeleportKind.SPAWN);
        frozen = false;

        var started = engine.launch(ALEX, Destination.at(SPAWN), TeleportKind.SPAWN);

        assertThat(started.isOk()).isTrue();
        assertThat(warmups.pending()).isEqualTo(1);
    }

    @Test
    void anotherPlayerIsNotHeldBySomeoneElsesFreeze() {
        var started = engine.launch(SAM, Destination.at(SPAWN), TeleportKind.SPAWN);

        assertThat(started.isOk()).isTrue();
        assertThat(notifier.keys()).doesNotContain(FROZEN_LINE);
    }
}
