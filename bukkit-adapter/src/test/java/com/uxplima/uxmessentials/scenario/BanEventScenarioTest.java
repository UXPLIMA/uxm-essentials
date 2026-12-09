package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerTempbanEvent;
import com.uxplima.uxmessentials.api.bukkit.event.moderation.UxmPlayerUnbanEvent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockbukkit.mockbukkit.MockBukkit;

/** A plugin hears a ban and the unban that lifts it, without asking the query again. */
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BanEventScenarioTest {

    private RunningPlugin running;
    private final Heard heard = new Heard();

    @BeforeAll
    void start() {
        running = RunningPlugin.start(Map.of());
        running.server.getPluginManager().registerEvents(heard, MockBukkit.createMockPlugin("BanMirror"));
    }

    @AfterAll
    void stop() {
        running.close();
    }

    @Test
    void anUnbanIsHeardAfterTheBan() {
        ScenarioPlayer moderator = running.join("Ines");
        moderator.setOp(true);
        UUID target = running.join("Jago").getUniqueId();

        running.run(moderator, "ban Jago spam");
        running.run(moderator, "unban Jago");

        assertThat(heard.bans).containsExactly(target);
        assertThat(heard.unbans).containsExactly(target);
        assertThat(running.problems()).isEmpty();
    }

    @Test
    void anUnbanOfAPlayerWhoIsNotBannedRaisesNothing() {
        ScenarioPlayer moderator = running.join("Kofi");
        moderator.setOp(true);
        UUID free = running.join("Lior").getUniqueId();

        running.run(moderator, "unban Lior");

        assertThat(heard.unbans).doesNotContain(free);
    }

    static final class Heard implements Listener {

        final List<UUID> bans = new CopyOnWriteArrayList<>();
        final List<UUID> unbans = new CopyOnWriteArrayList<>();

        @EventHandler
        public void onBan(UxmPlayerTempbanEvent event) {
            bans.add(event.getPlayerId());
        }

        @EventHandler
        public void onUnban(UxmPlayerUnbanEvent event) {
            unbans.add(event.getPlayerId());
        }
    }
}
