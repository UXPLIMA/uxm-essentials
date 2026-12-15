package com.uxplima.uxmessentials.holograms.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class NearbyHolograms {

    public static final int DEFAULT_RADIUS = 16;

    public static final int MAX_RADIUS = 256;

    private final HologramRepository repository;
    private final Notifier notifier;

    public NearbyHolograms(HologramRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public static int clampRadius(int raw) {
        return Math.min(MAX_RADIUS, Math.max(1, raw));
    }

    public List<Hologram> nearby(PlayerRef viewer, Position origin, int radius) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(origin, "origin");
        int bounded = clampRadius(radius);
        List<Match> matches = withinRadius(origin, bounded);
        if (matches.isEmpty()) {
            notifier.send(
                    viewer, HologramsMessageKey.HOLOGRAM_NEARBY_EMPTY, Map.of("radius", Integer.toString(bounded)));
            return List.of();
        }
        notifier.send(
                viewer,
                HologramsMessageKey.HOLOGRAM_NEARBY_HEADER,
                Map.of("count", Integer.toString(matches.size()), "radius", Integer.toString(bounded)));
        for (Match match : matches) {
            notifier.send(
                    viewer,
                    HologramsMessageKey.HOLOGRAM_NEARBY_ENTRY,
                    Map.of(
                            "name", match.hologram().name().value(),
                            "distance", String.format(Locale.ROOT, "%.1f", match.distance())));
        }
        return matches.stream().map(Match::hologram).toList();
    }

    private List<Match> withinRadius(Position origin, int radius) {
        List<Match> matches = new ArrayList<>();
        for (Hologram hologram : repository.all()) {
            double distance = origin.distanceTo(hologram.location());
            if (distance <= radius) {
                matches.add(new Match(hologram, distance));
            }
        }
        matches.sort(Comparator.comparingDouble(Match::distance));
        return matches;
    }

    private record Match(Hologram hologram, double distance) {}
}
