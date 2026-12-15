package com.uxplima.uxmessentials.holograms.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.junit.jupiter.api.Test;

class HologramRefreshTaskTest {

    private static final WorldRef WORLD = new WorldRef(new UUID(0L, 1L), "world");
    private static final int BASE = 20;

    private final List<String> refreshed = new ArrayList<>();

    @Test
    void aStaticHologramWithAPlaceholderRedrawsAtThePlaceholderInterval() {
        HologramRefreshTask task = task(List.of(hologram("online", "Online: %server_online%")), 40);

        tick(task, 4);

        assertThat(refreshed).containsExactly("online", "online");
    }

    @Test
    void aStaticHologramWithoutAPlaceholderNeverRedraws() {
        HologramRefreshTask task = task(List.of(hologram("welcome", "Welcome, 100% fun")), 40);

        tick(task, 4);

        assertThat(refreshed).isEmpty();
    }

    @Test
    void anIntervalSetOnTheHologramWinsOverThePlaceholderInterval() {
        Hologram every20 = hologram("fast", "Online: %server_online%").withRefreshIntervalTicks(20);
        HologramRefreshTask task = task(List.of(every20), 60);

        tick(task, 3);

        assertThat(refreshed).containsExactly("fast", "fast", "fast");
    }

    @Test
    void aPlaceholderIntervalOfZeroKeepsPlaceholderHologramsStatic() {
        HologramRefreshTask task = task(List.of(hologram("online", "Online: %server_online%")), 0);

        tick(task, 4);

        assertThat(refreshed).isEmpty();
    }

    private HologramRefreshTask task(List<Hologram> holograms, int placeholderTicks) {
        return new HologramRefreshTask(
                () -> holograms,
                hologram -> refreshed.add(hologram.name().value()),
                new Silent(),
                BASE,
                placeholderTicks);
    }

    private static void tick(HologramRefreshTask task, int times) {
        for (int i = 0; i < times; i++) {
            task.tick();
        }
    }

    private static Hologram hologram(String name, String line) {
        return Hologram.create(
                HologramName.of(name),
                Position.of(WORLD, 0, 70, 0),
                List.of(new HologramLine(line)),
                Instant.parse("2026-12-14T12:00:00Z"));
    }

    private static final class Silent implements Logger {

        @Override
        public void info(String message, Object... args) {}

        @Override
        public void warn(String message, Object... args) {}

        @Override
        public void error(String message, Throwable cause) {}

        @Override
        public void debug(String message, Object... args) {}
    }
}
