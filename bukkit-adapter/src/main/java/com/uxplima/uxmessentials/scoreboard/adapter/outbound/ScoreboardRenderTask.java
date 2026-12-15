package com.uxplima.uxmessentials.scoreboard.adapter.outbound;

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
public final class ScoreboardRenderTask extends AbstractHudRenderTask {

    private final ScoreboardRenderer renderer;

    public ScoreboardRenderTask(
            Scheduler scheduler,
            ScoreboardRenderer renderer,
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
        return "scoreboard render tick failed";
    }
}
