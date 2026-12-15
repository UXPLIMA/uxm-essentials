package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.FreezeSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class NetworkFreeze {

    private static final int REMEMBERED = 4096;

    private final Sanctions sanctions;
    private final FreezeSync sync;
    private final NetworkPresence presence;
    private final Notifier notifier;
    private final Clock clock;
    private final RecentIds applied = new RecentIds();
    private final Map<UUID, Instant> lastChange = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Instant> eldest) {
            return size() > REMEMBERED;
        }
    };

    public NetworkFreeze(
            Sanctions sanctions, FreezeSync sync, NetworkPresence presence, Notifier notifier, Clock clock) {
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean isFrozen(PlayerRef target) {
        return sanctions.isFrozen(Objects.requireNonNull(target, "target"));
    }

    public void changeHere(PlayerRef target, boolean frozen) {
        Objects.requireNonNull(target, "target");
        Instant at = clock.instant();
        synchronized (lastChange) {
            lastChange.put(target.uuid(), at);
            apply(target, frozen);
        }
        String heldOn = presence.find(target.uuid()).map(OnlinePlayer::server).orElse(presence.localServer());
        sync.freezeChanged(target, frozen, at, heldOn);
    }

    public void announceCleared() {
        sync.cleared(clock.instant());
    }

    public void changedElsewhere(UUID frame, PlayerRef target, boolean frozen, Instant at) {
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(at, "at");
        if (!applied.firstTime(frame)) {
            return;
        }
        synchronized (lastChange) {
            Instant last = lastChange.get(target.uuid());
            if (last != null && at.isBefore(last)) {
                return;
            }
            lastChange.put(target.uuid(), at);
            apply(target, frozen);
        }
        boolean here = presence.find(target.uuid())
                .filter(online -> online.server().equals(presence.localServer()))
                .isPresent();
        if (here) {
            notifier.send(
                    target,
                    frozen ? ModerationMessageKey.FREEZE_NOTIFY_TARGET : ModerationMessageKey.UNFREEZE_NOTIFY_TARGET);
        }
    }

    private void apply(PlayerRef target, boolean frozen) {
        if (frozen) {
            sanctions.freeze(target);
        } else {
            sanctions.unfreeze(target);
        }
    }
}
