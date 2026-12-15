package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.AbstractHudRenderTask;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TablistRenderTask extends AbstractHudRenderTask {

    private final TablistRenderer renderer;

    public TablistRenderTask(
            Scheduler scheduler,
            TablistRenderer renderer,
            AnimationRegistry animations,
            Logger log,
            Supplier<Duration> interval,
            BooleanSupplier running) {
        super(scheduler, animations, log, interval, running);
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @Override
    protected void renderFor(Player player) {
        renderer.renderFor(player);
    }

    @Override
    protected String tickFailureMessage() {
        return "tablist render tick failed";
    }
}
