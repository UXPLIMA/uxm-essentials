package com.uxplima.uxmessentials.shared.application.networkpresence;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresenceBroadcast;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameIndex;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;
import org.jspecify.annotations.Nullable;

public final class TrackNetworkPresence {

    private final NetworkRoster roster;
    private final NetworkPresenceBroadcast broadcast;
    private final PlayerNameIndex names;
    private final long session;
    private final Object lock = new Object();
    private long sequence;
    private volatile Function<PlayerRef, PresenceTraits> traitsOf = player -> PresenceTraits.PLAIN;
    private final ConcurrentHashMap<String, Parts> partsByOrigin = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RosterStamp> answeredByOrigin = new ConcurrentHashMap<>();

    public TrackNetworkPresence(
            NetworkRoster roster, NetworkPresenceBroadcast broadcast, PlayerNameIndex names, Clock clock) {
        this.roster = Objects.requireNonNull(roster, "roster");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.names = Objects.requireNonNull(names, "names");
        this.session = Objects.requireNonNull(clock, "clock").millis();
    }

    public void readTraitsWith(Function<PlayerRef, PresenceTraits> traits) {
        this.traitsOf = Objects.requireNonNull(traits, "traits");
        for (RosterMember member : roster.localMembers()) {
            retrait(member.player().uuid());
        }
    }

    public void joined(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        PresenceTraits traits = traitsOf.apply(player);
        synchronized (lock) {
            roster.addLocal(player, traits);
            broadcast.joined(nextStamp(), player, traits);
        }
    }

    public void retrait(UUID player) {
        Objects.requireNonNull(player, "player");
        PlayerRef here = roster.local(player);
        if (here == null) {
            return;
        }
        PresenceTraits traits = traitsOf.apply(here);
        synchronized (lock) {
            if (roster.retraitLocal(player, traits)) {
                broadcast.joined(nextStamp(), here, traits);
            }
        }
    }

    public void left(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        synchronized (lock) {
            roster.removeLocal(player.uuid());
            broadcast.left(nextStamp(), player);
        }
    }

    public void announce(boolean replyRequested) {
        roster.expire();
        for (RosterMember member : roster.localMembers()) {
            PresenceTraits traits = traitsOf.apply(member.player());
            roster.retraitLocal(member.player().uuid(), traits);
        }
        partsByOrigin.keySet().removeIf(origin -> !roster.hasRoster(origin));
        answeredByOrigin.keySet().removeIf(origin -> !roster.hasRoster(origin));
        sendRoster(replyRequested);
    }

    public void remoteJoined(String origin, RosterStamp stamp, PlayerRef player, PresenceTraits traits) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(traits, "traits");
        if (roster.applyJoin(origin, stamp, player, traits)) {
            names.learn(player.uuid(), player.name());
        }
    }

    public void remoteLeft(String origin, RosterStamp stamp, PlayerRef player) {
        Objects.requireNonNull(player, "player");
        roster.applyLeave(origin, stamp, player);
    }

    public void remoteRoster(
            String origin, RosterStamp stamp, boolean replyRequested, int part, int parts, List<RosterMember> players) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(stamp, "stamp");
        Objects.requireNonNull(players, "players");
        if (parts < 1 || part < 0 || part >= parts) {
            throw new IllegalArgumentException("part " + part + " of " + parts + " is not a roster part");
        }
        List<RosterMember> complete = parts == 1 ? players : collect(origin, stamp, part, parts, players);
        if (complete != null) {
            for (PlayerRef learned : roster.applyRoster(origin, stamp, complete)) {
                names.learn(learned.uuid(), learned.name());
            }
        }
        if (replyRequested && !stamp.equals(answeredByOrigin.put(origin, stamp))) {
            sendRoster(false);
        }
    }

    public void remoteAlive(String origin) {
        roster.heardFrom(Objects.requireNonNull(origin, "origin"));
    }

    private void sendRoster(boolean replyRequested) {
        synchronized (lock) {
            broadcast.roster(nextStamp(), replyRequested, roster.localMembers());
        }
    }

    private @Nullable List<RosterMember> collect(
            String origin, RosterStamp stamp, int part, int parts, List<RosterMember> players) {
        List<List<RosterMember>> done = new ArrayList<>(1);
        partsByOrigin.compute(origin, (key, pending) -> {
            Parts collecting = pending;
            if (collecting == null || newer(stamp, collecting.stamp())) {
                collecting = new Parts(stamp, parts, Map.of());
            } else if (!stamp.equals(collecting.stamp()) || parts != collecting.parts()) {
                return collecting;
            }
            Map<Integer, List<RosterMember>> received = new HashMap<>(collecting.received());
            received.put(part, List.copyOf(players));
            if (received.size() < parts) {
                return new Parts(stamp, parts, Map.copyOf(received));
            }
            List<RosterMember> all = new ArrayList<>();
            for (int i = 0; i < parts; i++) {
                all.addAll(Objects.requireNonNull(received.get(i), "part"));
            }
            done.add(all);
            return null;
        });
        return done.isEmpty() ? null : done.get(0);
    }

    private static boolean newer(RosterStamp candidate, RosterStamp than) {
        return candidate.session() != than.session()
                ? candidate.session() > than.session()
                : candidate.sequence() > than.sequence();
    }

    private RosterStamp nextStamp() {
        sequence++;
        return new RosterStamp(session, sequence);
    }

    private record Parts(RosterStamp stamp, int parts, Map<Integer, List<RosterMember>> received) {}
}
