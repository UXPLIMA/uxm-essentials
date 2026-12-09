package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * Commands that cannot do what was asked say why, about the right player: a take larger than the target's balance,
 * mail addressed to yourself, a freeze of a frozen player and a release of one who is not frozen.
 */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CommandAnswerScenarioTest {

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
    void aTakeLargerThanTheBalanceNamesTheTargetsBalance() {
        ScenarioPlayer staff = running.join("Quin");
        running.join("Rhea");
        staff.setOp(true);
        running.run(staff, "eco set Rhea 5");
        RunningPlugin.said(staff);

        running.run(staff, "eco take Rhea 1000");

        assertThat(RunningPlugin.saidPlain(staff))
                .anyMatch(line -> line.contains("Rhea") && line.contains("only has"))
                .noneMatch(line -> line.contains("afford"));
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void mailToYourselfIsRefused() {
        ScenarioPlayer player = running.join("Sora");
        RunningPlugin.said(player);

        running.run(player, "mail send Sora hello me");

        assertThat(RunningPlugin.saidPlain(player)).anyMatch(line -> line.contains("cannot send mail to yourself"));
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aRepeatedFreezeOrAReleaseOfAFreePlayerSaysSo() {
        ScenarioPlayer staff = running.join("Tova");
        ScenarioPlayer player = running.join("Ugo");
        staff.setOp(true);
        running.run(staff, "freeze Ugo");
        RunningPlugin.said(staff);
        RunningPlugin.said(player);

        running.run(staff, "freeze Ugo");

        assertThat(RunningPlugin.saidPlain(staff)).anyMatch(line -> line.contains("already frozen"));
        assertThat(RunningPlugin.saidPlain(player)).as("not told again").isEmpty();

        running.run(staff, "unfreeze Ugo");
        RunningPlugin.said(staff);
        running.run(staff, "unfreeze Ugo");

        assertThat(RunningPlugin.saidPlain(staff)).anyMatch(line -> line.contains("is not frozen"));
        assertThat(running.problems()).isEmpty();
    }
}
