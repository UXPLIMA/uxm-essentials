package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.WorldBorder;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.RtpAreaSource;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitRtpAreaSource implements RtpAreaSource {

    static final Duration BORDER_REFRESH = Duration.ofSeconds(1);

    private record Border(double centerX, double centerZ, double size) {}

    private final Server server;
    private final AtomicReference<RtpWorldSettings> settings;
    private final Map<UUID, Border> borders = new ConcurrentHashMap<>();
    private final AtomicReference<@Nullable AutoCloseable> refreshing = new AtomicReference<>();

    public BukkitRtpAreaSource(Server server, RtpWorldSettings settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.settings = new AtomicReference<>(Objects.requireNonNull(settings, "settings"));
    }

    public RtpWorldSettings current() {
        return Objects.requireNonNull(settings.get(), "settings");
    }

    public RtpWorldSettings updateRadii(double minRadius, double maxRadius) {
        RtpWorldSettings updated = current().withRadii(minRadius, maxRadius);
        settings.set(updated);
        return updated;
    }

    public void startBorderRefresh(Scheduler scheduler) {
        Objects.requireNonNull(scheduler, "scheduler");
        closeQuietly(refreshing.getAndSet(scheduler.repeatGlobal(this::refreshBorders, Duration.ZERO, BORDER_REFRESH)));
    }

    public void stopBorderRefresh() {
        closeQuietly(refreshing.getAndSet(null));
    }

    void refreshBorders() {
        Map<UUID, Border> seen = new HashMap<>();
        for (World world : server.getWorlds()) {
            WorldBorder border = world.getWorldBorder();
            seen.put(
                    world.getUID(),
                    new Border(border.getCenter().getX(), border.getCenter().getZ(), border.getSize()));
        }
        borders.putAll(seen);
        borders.keySet().retainAll(seen.keySet());
    }

    private static void closeQuietly(@Nullable AutoCloseable handle) {
        if (handle == null) {
            return;
        }
        try {
            handle.close();
        } catch (Exception uncancellable) {
            // ignored
        }
    }

    @Override
    public Optional<SafeSearchArea> areaFor(WorldRef worldRef) {
        Objects.requireNonNull(worldRef, "worldRef");
        Border border = borders.get(worldRef.uid());
        if (border == null) {
            return Optional.empty();
        }
        double borderRadius = border.size() / 2.0;
        RtpWorldSettings current = current();
        double max = Math.min(current.maxRadius(), borderRadius);
        if (max < current.minRadius()) {
            return Optional.empty();
        }
        return Optional.of(new SafeSearchArea(
                worldRef, border.centerX(), border.centerZ(), current.minRadius(), current.maxRadius(), borderRadius));
    }
}
