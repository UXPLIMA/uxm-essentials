package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class FreezeHoldingArea {

    private final Supplier<@Nullable Location> source;

    private volatile @Nullable Location destination;

    private final FreezeTeleports ownTeleports;
    private final Logger log;

    private final Map<UUID, Location> origins = new ConcurrentHashMap<>();

    private final Set<UUID> held = ConcurrentHashMap.newKeySet();

    public FreezeHoldingArea(Supplier<@Nullable Location> source, FreezeTeleports ownTeleports, Logger log) {
        this.source = Objects.requireNonNull(source, "source");
        this.ownTeleports = Objects.requireNonNull(ownTeleports, "ownTeleports");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void warmUp() {
        destination = source.get();
    }

    private @Nullable Location destination() {
        Location resolved = destination;
        return resolved == null ? null : resolved.clone();
    }

    public static Optional<Location> parse(String raw, Logger log) {
        Objects.requireNonNull(raw, "raw");
        Objects.requireNonNull(log, "log");
        if (raw.isBlank()) {
            return Optional.empty();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length != 4 && parts.length != 6) {
            log.warn("event=security_holding_area_malformed value={}", raw);
            return Optional.empty();
        }
        World world = Bukkit.getWorld(parts[0].strip());
        if (world == null) {
            log.warn("event=security_holding_area_unknown_world value={}", raw);
            return Optional.empty();
        }
        try {
            Location location = new Location(
                    world,
                    Double.parseDouble(parts[1].strip()),
                    Double.parseDouble(parts[2].strip()),
                    Double.parseDouble(parts[3].strip()));
            if (parts.length == 6) {
                location.setYaw(Float.parseFloat(parts[4].strip()));
                location.setPitch(Float.parseFloat(parts[5].strip()));
            }
            return Optional.of(location);
        } catch (NumberFormatException malformed) {
            log.warn("event=security_holding_area_malformed value={}", raw);
            return Optional.empty();
        }
    }

    public boolean isConfigured() {
        return destination() != null;
    }

    public void hold(Player player) {
        Objects.requireNonNull(player, "player");
        Location target = destination();
        if (target == null) {
            return;
        }
        UUID id = player.getUniqueId();
        origins.putIfAbsent(id, player.getLocation());
        held.add(id);
        if (!ownTeleports.teleport(player, target)) {
            origins.remove(id);
            held.remove(id);
            log.warn("event=security_holding_area_move_failed player={}", player.getName());
        }
    }

    public void release(Player player) {
        Objects.requireNonNull(player, "player");
        UUID id = player.getUniqueId();
        Location origin = origins.remove(id);
        if (!held.remove(id) || origin == null) {
            return;
        }
        if (!ownTeleports.teleport(player, origin)) {
            log.warn("event=security_holding_area_return_failed player={}", player.getName());
        }
    }

    public void clearAll() {
        origins.clear();
        held.clear();
    }
}
