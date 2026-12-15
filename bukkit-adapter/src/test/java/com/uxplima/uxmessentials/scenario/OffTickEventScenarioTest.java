package com.uxplima.uxmessentials.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import io.papermc.paper.event.player.AsyncChatEvent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

@Tag("integration")
class OffTickEventScenarioTest {

    private static final long HELD_TICKS = 15 * 20L;

    @Test
    void aChatLineAListenerHoldsWhileTheServerTicksOnIsStillSeenThrough() {
        try (RunningPlugin running = RunningPlugin.start()) {
            ScenarioPlayer speaker = running.join("Hana");
            Plugin watcher = MockBukkit.createMockPlugin("SlowChat");
            CountDownLatch ticked = new CountDownLatch(1);
            running.server.getGlobalRegionScheduler().runDelayed(watcher, task -> ticked.countDown(), HELD_TICKS);
            SlowListener slow = new SlowListener(ticked);
            running.server.getPluginManager().registerEvents(slow, watcher);

            AsyncChatEvent line = running.chat(speaker, "hello");

            assertThat(slow.seen).as("the slow listener saw the line").isTrue();
            assertThat(line.isCancelled()).isFalse();
            assertThat(running.problems()).isEmpty();
        }
    }

    static final class SlowListener implements Listener {

        private final CountDownLatch ticked;
        final AtomicBoolean seen = new AtomicBoolean();

        SlowListener(CountDownLatch ticked) {
            this.ticked = ticked;
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onChat(AsyncChatEvent event) throws InterruptedException {
            if (ticked.await(30, TimeUnit.SECONDS)) {
                seen.set(true);
            }
        }
    }
}
