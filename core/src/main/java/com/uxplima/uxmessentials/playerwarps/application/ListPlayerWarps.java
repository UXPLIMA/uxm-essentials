package com.uxplima.uxmessentials.playerwarps.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListPlayerWarps {

    private final PlayerWarpRepository repository;
    private final Notifier notifier;

    public ListPlayerWarps(PlayerWarpRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public List<PlayerWarp> ownedList(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return repository.ownedBy(viewer);
    }

    public Optional<PlayerWarp> info(PlayerRef viewer, PlayerWarpName name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(viewer, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return found;
        }
        notifier.send(viewer, PlayerwarpsMessageKey.PWARP_INFO, summary(found.get()));
        return found;
    }

    private static Map<String, String> summary(PlayerWarp warp) {
        return Map.of(
                "warp", warp.name().value(),
                "owner", warp.ownerName(),
                "access", warp.access().name(),
                "price", warp.price().amount().toPlainString(),
                "visits", Long.toString(warp.visits().count()),
                "rating", averageStars(warp.ratings()));
    }

    private static String averageStars(RatingSummary ratings) {
        return new BigDecimal(Double.toString(ratings.average()))
                .setScale(1, RoundingMode.HALF_UP)
                .toPlainString();
    }

    public List<PlayerWarp> own(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<PlayerWarp> owned = ownedList(viewer);
        if (owned.isEmpty()) {
            notifier.send(viewer, PlayerwarpsMessageKey.PWARP_LIST_EMPTY);
            return owned;
        }
        notifier.send(viewer, PlayerwarpsMessageKey.PWARP_LIST_HEADER, Map.of("count", Integer.toString(owned.size())));
        for (PlayerWarp warp : owned) {
            notifier.send(
                    viewer,
                    PlayerwarpsMessageKey.PWARP_LIST_ENTRY,
                    Map.of("warp", warp.name().value()));
        }
        return owned;
    }

    public List<PlayerWarp> publicOf(PlayerRef viewer, PlayerRef owner, String ownerName) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        List<PlayerWarp> shown = repository.publicOwnedBy(owner);
        if (shown.isEmpty()) {
            notifier.send(viewer, PlayerwarpsMessageKey.PWARP_LIST_OTHER_EMPTY, Map.of("player", ownerName));
            return shown;
        }
        notifier.send(
                viewer,
                PlayerwarpsMessageKey.PWARP_LIST_OTHER_HEADER,
                Map.of("player", ownerName, "count", Integer.toString(shown.size())));
        for (PlayerWarp warp : shown) {
            notifier.send(
                    viewer,
                    PlayerwarpsMessageKey.PWARP_LIST_OTHER_ENTRY,
                    Map.of("warp", warp.name().value(), "player", ownerName));
        }
        return shown;
    }
}
