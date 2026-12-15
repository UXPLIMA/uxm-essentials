package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramPage;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramRefreshTask {

    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s]+%");

    private final Supplier<List<Hologram>> holograms;
    private final Consumer<Hologram> refresh;
    private final Logger log;
    private final int baseTicks;
    private final int placeholderTicks;
    private long elapsedTicks;

    public HologramRefreshTask(
            Supplier<List<Hologram>> holograms,
            Consumer<Hologram> refresh,
            Logger log,
            int baseTicks,
            int placeholderTicks) {
        this.holograms = Objects.requireNonNull(holograms, "holograms");
        this.refresh = Objects.requireNonNull(refresh, "refresh");
        this.log = Objects.requireNonNull(log, "log");
        if (baseTicks <= 0) {
            throw new IllegalArgumentException("baseTicks must be positive: " + baseTicks);
        }
        this.baseTicks = baseTicks;
        if (placeholderTicks < 0) {
            throw new IllegalArgumentException("placeholderTicks must not be negative: " + placeholderTicks);
        }
        this.placeholderTicks = placeholderTicks;
    }

    public void tick() {
        elapsedTicks += baseTicks;
        for (Hologram hologram : holograms.get()) {
            if (isDue(hologram)) {
                refreshOne(hologram);
            }
        }
    }

    private void refreshOne(Hologram hologram) {
        try {
            refresh.accept(hologram);
        } catch (RuntimeException failure) {
            log.error("hologram refresh failed", failure);
        }
    }

    private boolean isDue(Hologram hologram) {
        int interval = interval(hologram);
        return interval > 0 && elapsedTicks % effectiveInterval(interval) == 0;
    }

    private int interval(Hologram hologram) {
        if (hologram.refreshes()) {
            return hologram.refreshIntervalTicks();
        }
        return placeholderTicks > 0 && holdsPlaceholder(hologram) ? placeholderTicks : 0;
    }

    private static boolean holdsPlaceholder(Hologram hologram) {
        if (anyPlaceholder(hologram.lines())) {
            return true;
        }
        List<HologramPage> pages = hologram.pages();
        return pages != null && pages.stream().anyMatch(page -> anyPlaceholder(page.lines()));
    }

    private static boolean anyPlaceholder(List<HologramLine> lines) {
        return lines.stream().anyMatch(line -> PLACEHOLDER.matcher(line.value()).find());
    }

    private int effectiveInterval(int interval) {
        return Math.max(baseTicks, interval - (interval % baseTicks));
    }
}
