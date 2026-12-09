package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * A list menu with nothing to list says so: one barrier in the middle of the grid instead of a blank window. Once
 * there is something to list the barrier gives its slot back.
 */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EmptyMenuScenarioTest {

    private static final int MIDDLE = 22;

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
    void anEmptyListMenuShowsOneBarrierInTheMiddle() {
        ScenarioPlayer player = running.join("Mira");

        for (String command : List.of("warp", "kit", "ignorelist", "mail", "bank")) {
            running.run(player, command);

            ItemStack middle = player.getOpenInventory().getTopInventory().getItem(MIDDLE);
            assertThat(middle).as(command).isNotNull();
            assertThat(middle.getType()).as(command).isEqualTo(Material.BARRIER);
            player.closeInventory();
        }
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void theBarrierGoesOnceThereIsSomethingToList() {
        ScenarioPlayer player = running.join("Nell");
        running.join("Otto");
        running.run(player, "ignore Otto");

        running.run(player, "ignorelist");

        ItemStack middle = player.getOpenInventory().getTopInventory().getItem(MIDDLE);
        assertThat(middle == null || middle.getType() != Material.BARRIER).isTrue();
        assertThat(player.getOpenInventory().getTopInventory().getItem(0)).isNotNull();
        assertThat(running.problems()).isEmpty();
    }
}
