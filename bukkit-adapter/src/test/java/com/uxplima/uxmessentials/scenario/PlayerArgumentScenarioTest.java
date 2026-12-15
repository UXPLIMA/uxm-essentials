package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.parallel.Isolated;

@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Isolated
class PlayerArgumentScenarioTest {

    private static final String POKED = "poked";
    private static final String POKE = "command {\n"
            + "  name = \"poke\"\n"
            + "  description = \"Poke a player\"\n"
            + "  cost = 0\n"
            + "}\n"
            + "arguments = [\n"
            + "  { name = \"target\", type = online-player }\n"
            + "]\n"
            + "actions = [\"message:" + POKED + " %arg_target%\"]\n";

    private RunningPlugin running;

    @BeforeAll
    void start() {
        running = RunningPlugin.start(Map.of("commands/custom/poke.conf", POKE));
    }

    @AfterAll
    void stop() {
        running.close();
    }

    @Test
    void aFloodgateNameALongNameAndASelectorAreEachReached() {
        ScenarioPlayer staff = running.join("Stella");
        staff.setOp(true);
        ScenarioPlayer bedrock = running.join("*BedrockGamer123");
        ScenarioPlayer forwarded = running.join("a_name_longer_than_sixteen");
        bedrock.setFoodLevel(2);
        forwarded.setFoodLevel(2);

        running.run(staff, "feed *bedrockgamer123");
        running.run(staff, "feed a_name_longer_than_sixteen");

        assertThat(bedrock.getFoodLevel()).isEqualTo(20);
        assertThat(forwarded.getFoodLevel()).isEqualTo(20);

        bedrock.setFoodLevel(2);
        forwarded.setFoodLevel(2);
        running.run(staff, "feed @a");

        assertThat(List.of(bedrock.getFoodLevel(), forwarded.getFoodLevel())).containsOnly(20);
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aCustomCommandNeverRunsItsActionsForAPlayerArgumentThatNamedNobodyHere() {
        ScenarioPlayer poker = running.join("Pia");
        running.join("Paolo");
        RunningPlugin.said(poker);

        running.run(poker, "poke Nobody");
        assertThat(RunningPlugin.said(poker))
                .as("the sender is told nobody has the name, and nothing ran")
                .singleElement()
                .asString()
                .contains("Nobody")
                .doesNotContain(POKED);

        running.run(poker, "poke paolo");
        assertThat(RunningPlugin.said(poker))
                .anySatisfy(line -> assertThat(line).contains(POKED + " Paolo"));
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void aNameNobodyHoldsIsAnsweredInThePluginsWords() {
        ScenarioPlayer staff = running.join("Sage");
        staff.setOp(true);
        RunningPlugin.said(staff);

        running.run(staff, "sudo *Nobody say hi");

        assertThat(RunningPlugin.said(staff))
                .singleElement()
                .asString()
                .contains("*Nobody")
                .doesNotContainIgnoringCase("no player was found");
        assertThat(running.problems()).isEmpty();
    }
}
