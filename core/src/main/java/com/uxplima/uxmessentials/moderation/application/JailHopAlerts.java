package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.moderation.application.port.JailSync;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class JailHopAlerts {

    static final Duration QUIET = Duration.ofMinutes(5);

    private final SanctionBroadcast staff;
    private final JailSync sync;
    private final Clock clock;
    private final RecentIds reports = new RecentIds();
    private final Map<String, Instant> lastTold = new ConcurrentHashMap<>();

    public JailHopAlerts(SanctionBroadcast staff, JailSync sync, Clock clock) {
        this.staff = Objects.requireNonNull(staff, "staff");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void failedHere(PlayerRef who, String jail) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(jail, "jail");
        if (due(who.uuid(), jail)) {
            announce(who.name(), jail);
            sync.hopFailed(who, jail);
        }
    }

    public void failedOnPeer(UUID report, UUID target, String playerName, String jail) {
        Objects.requireNonNull(report, "report");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(playerName, "playerName");
        Objects.requireNonNull(jail, "jail");
        if (reports.firstTime(report) && due(target, jail)) {
            announce(playerName, jail);
        }
    }

    private boolean due(UUID player, String jail) {
        Instant now = clock.instant();
        lastTold.values().removeIf(told -> !now.isBefore(told.plus(QUIET)));
        return lastTold.putIfAbsent(player + "/" + jail.toLowerCase(Locale.ROOT), now) == null;
    }

    private void announce(String playerName, String jail) {
        staff.announce(ModerationMessageKey.JAIL_HOP_STAFF_FAILED, Map.of("player", playerName, "jail", jail));
    }
}
