package com.uxplima.uxmessentials.playerstate.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.NearbyPlayers;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListNearby {

    public static final int DEFAULT_RADIUS = 200;

    public static final int MAX_RADIUS = 5_000;

    private final NearbyPlayers nearby;
    private final Notifier notifier;

    public ListNearby(NearbyPlayers nearby, Notifier notifier) {
        this.nearby = Objects.requireNonNull(nearby, "nearby");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void near(PlayerRef viewer) {
        near(viewer, DEFAULT_RADIUS);
    }

    public void near(PlayerRef viewer, int radius) {
        Objects.requireNonNull(viewer, "viewer");
        int clamped = Math.max(1, Math.min(radius, MAX_RADIUS));
        nearby.within(viewer, clamped, found -> render(viewer, clamped, found));
    }

    private void render(PlayerRef viewer, int clamped, List<NearbyPlayers.Nearby> found) {
        if (found.isEmpty()) {
            notifier.send(viewer, PlayerstateMessageKey.NEAR_EMPTY, Map.of("radius", Integer.toString(clamped)));
            return;
        }
        notifier.send(
                viewer,
                PlayerstateMessageKey.NEAR_HEADER,
                Map.of("count", Integer.toString(found.size()), "radius", Integer.toString(clamped)));
        for (NearbyPlayers.Nearby hit : found) {
            notifier.send(
                    viewer,
                    PlayerstateMessageKey.NEAR_ENTRY,
                    Map.of("player", hit.who().name(), "distance", Integer.toString(hit.distance())));
        }
    }
}
