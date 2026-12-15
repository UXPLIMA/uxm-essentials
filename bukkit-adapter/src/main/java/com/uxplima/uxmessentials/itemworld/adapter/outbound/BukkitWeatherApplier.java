package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.Objects;

import org.bukkit.World;

import com.uxplima.uxmessentials.itemworld.domain.WeatherSpec;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWeatherApplier {

    private static final int TICKS_PER_SECOND = 20;

    private BukkitWeatherApplier() {}

    public static void apply(World world, WeatherSpec spec) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(spec, "spec");
        switch (spec.kind()) {
            case CLEAR -> {
                world.setStorm(false);
                world.setThundering(false);
            }
            case RAIN -> {
                world.setStorm(true);
                world.setThundering(false);
            }
            case THUNDER -> {
                world.setStorm(true);
                world.setThundering(true);
            }
        }
        spec.durationSeconds().ifPresent(seconds -> {
            int ticks = seconds * TICKS_PER_SECOND;
            world.setWeatherDuration(ticks);
            world.setThunderDuration(ticks);
        });
    }
}
