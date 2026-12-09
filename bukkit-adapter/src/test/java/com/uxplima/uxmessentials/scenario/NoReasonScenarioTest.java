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
 * A sanction given without a reason reads "no reason given" wherever its reason goes: the staff broadcast, the
 * punished player's line and the lists. The broadcast is a moderation line, not an error.
 */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NoReasonScenarioTest {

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
    void aSanctionWithoutAReasonSaysSoInTheBroadcastAndToThePlayer() {
        ScenarioPlayer mod = running.join("Juno");
        ScenarioPlayer watcher = running.join("Kade");
        ScenarioPlayer player = running.join("Lior");
        mod.setOp(true);
        watcher.setOp(true);
        running.run(mod, "setjail cell");
        RunningPlugin.said(mod);
        RunningPlugin.said(watcher);
        RunningPlugin.said(player);

        running.run(mod, "mute Lior 10m");
        running.run(mod, "jail Lior cell 10m");

        List<String> broadcast = RunningPlugin.saidPlain(watcher);
        assertThat(broadcast)
                .anyMatch(line -> line.contains("muted") && line.contains("(no reason given)"))
                .noneMatch(line -> line.contains("()"))
                .noneMatch(line -> line.startsWith("error"));
        List<String> told = RunningPlugin.saidPlain(player);
        assertThat(told)
                .anyMatch(line -> line.contains("muted") && line.endsWith("no reason given"))
                .anyMatch(line -> line.contains("jailed") && line.endsWith("no reason given"));

        running.run(mod, "jailed");
        assertThat(RunningPlugin.saidPlain(mod))
                .anyMatch(line -> line.contains("Lior") && line.contains("(no reason given)"));
        assertThat(running.problems()).isEmpty();
    }
}
