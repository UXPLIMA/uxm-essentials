package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * A teleport or trade request reaches only a player who would hear from the sender: one who ignores the sender is
 * not asked, and the sender is told they cannot send that player a request; one vanished from the sender is not
 * there for them at all, so the request is answered as for a name nobody online holds and the vanished player never
 * hears of it.
 */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RequestReachScenarioTest {

    private RunningPlugin running;

    @BeforeAll
    void start() {
        running = RunningPlugin.start(Map.of());
    }

    @AfterAll
    void stop() {
        running.close();
    }

    @Test
    void aPlayerWhoIgnoresTheSenderGetsNoTeleportOrTradeRequest() {
        ScenarioPlayer arlo = running.join("Arlo");
        ScenarioPlayer bree = running.join("Bree");
        running.run(bree, "ignore Arlo");
        RunningPlugin.said(bree);
        RunningPlugin.said(arlo);

        for (String request : List.of("tpa Bree", "tpahere Bree")) {
            running.run(arlo, request);

            assertThat(RunningPlugin.saidPlain(arlo))
                    .as(request)
                    .anyMatch(line -> line.contains("cannot send that player a teleport request"));
        }
        running.run(arlo, "trade Bree");

        assertThat(RunningPlugin.saidPlain(arlo))
                .anyMatch(line -> line.contains("cannot send that player a trade request"));
        assertThat(RunningPlugin.saidPlain(bree)).noneMatch(line -> line.contains("Arlo"));
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void onceUnignoredTheRequestReachesThePlayerAgain() {
        ScenarioPlayer cleo = running.join("Cleo");
        ScenarioPlayer dara = running.join("Dara");
        running.run(dara, "ignore Cleo");
        running.run(dara, "unignore Cleo");
        RunningPlugin.said(dara);

        running.run(cleo, "tpa Dara");

        assertThat(RunningPlugin.saidPlain(dara)).anyMatch(line -> line.contains("Cleo"));
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aVanishedPlayerIsNotThereForASenderWhoMayNotSeeThem() {
        ScenarioPlayer staff = running.join("Ezra");
        ScenarioPlayer fenn = running.join("Fenn");
        staff.setOp(true);
        running.run(staff, "vanish");
        RunningPlugin.said(staff);
        RunningPlugin.said(fenn);

        running.run(fenn, "tpa Ezra");
        running.run(fenn, "tpahere Ezra");
        running.run(fenn, "trade Ezra");

        assertThat(RunningPlugin.saidPlain(fenn))
                .noneMatch(line -> line.toLowerCase(java.util.Locale.ROOT).contains("sent"));
        assertThat(RunningPlugin.saidPlain(staff)).noneMatch(line -> line.contains("Fenn"));
        assertThat(running.problems()).isEmpty();
    }
}
