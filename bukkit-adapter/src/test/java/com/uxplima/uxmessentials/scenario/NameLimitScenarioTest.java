package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * A name longer than its column is a typing mistake, not a fault: the player is told the limit and the console stays
 * quiet. A new kit's id becomes a file name, so only letters, digits, {@code -} and {@code _} make one.
 */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NameLimitScenarioTest {

    private static final String LONG = "x".repeat(70);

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
    void aNameOverTheLimitIsAnsweredWithTheLimit() {
        ScenarioPlayer staff = running.join("Gale");
        staff.setOp(true);
        RunningPlugin.said(staff);

        for (String command : List.of(
                "warp " + LONG,
                "kit " + LONG,
                "warp create " + LONG,
                "setjail " + LONG,
                "jail del " + LONG,
                "jail Gale " + LONG)) {
            running.run(staff, command);

            assertThat(RunningPlugin.saidPlain(staff))
                    .as(command)
                    .anyMatch(line -> line.contains("empty or too long") && line.contains("64"))
                    .noneMatch(line -> line.contains("something went wrong"));
        }
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aKitIdThatIsNoFileNameIsRefused() throws Exception {
        ScenarioPlayer staff = running.join("Hale");
        staff.setOp(true);
        RunningPlugin.said(staff);

        for (String id : List.of("a/b", "../escape", "<red>x", "dot.ted")) {
            running.run(staff, "kit create " + id);

            assertThat(RunningPlugin.saidPlain(staff)).as(id).anyMatch(line -> line.contains("invalid kit name"));
        }
        try (var files = Files.walk(running.dataFolder())) {
            assertThat(files.map(path -> path.getFileName().toString()))
                    .noneMatch(name -> name.startsWith("escape") || name.equals("a") || name.contains("dot.ted"));
        }
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aKitIdOfLettersDigitsAndDashesIsCreated() {
        ScenarioPlayer staff = running.join("Iris");
        staff.setOp(true);
        RunningPlugin.said(staff);

        running.run(staff, "kit create başlangıç-2_a");

        assertThat(RunningPlugin.saidPlain(staff)).noneMatch(line -> line.contains("invalid kit name"));
        assertThat(running.dataFolder().resolve("modules/kits/kits/başlangıç-2_a.conf"))
                .exists();
        assertThat(running.problems()).isEmpty();
    }
}
