package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** The {@code /rtp} world picker names each world in the value colour, never as the raw tags behind it. */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RtpMenuScenarioTest {

    private RunningPlugin running;

    @BeforeAll
    void start() {
        running = RunningPlugin.start();
    }

    @AfterAll
    void stop() {
        running.close();
    }

    @Test
    void aWorldTileReadsTheWorldNameWithoutTags() {
        ScenarioPlayer player = running.join("Rita");

        running.run(player, "rtp");
        running.settle();

        List<String> lines = new ArrayList<>();
        for (ItemStack item : player.getOpenInventory().getTopInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) {
                continue;
            }
            Component name = item.getItemMeta().displayName();
            if (name != null) {
                lines.add(plain(name));
            }
            Objects.requireNonNullElse(item.getItemMeta().lore(), List.<Component>of()).stream()
                    .map(RtpMenuScenarioTest::plain)
                    .forEach(lines::add);
        }

        assertThat(lines).anySatisfy(line -> assertThat(line).contains(running.world.getName()));
        assertThat(lines).noneSatisfy(line -> assertThat(line).contains("<"));
        assertThat(running.problems()).isEmpty();
    }

    private static String plain(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line);
    }
}
