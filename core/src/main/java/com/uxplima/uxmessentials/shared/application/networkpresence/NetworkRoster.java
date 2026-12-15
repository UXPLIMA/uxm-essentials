package com.uxplima.uxmessentials.shared.application.networkpresence;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;
import org.jspecify.annotations.Nullable;

public final class NetworkRoster implements NetworkPresence {

    private static final Comparator<OnlinePlayer> BY_NAME =
            Comparator.comparing(presence -> presence.player().name().toLowerCase(Locale.ROOT));
    private static final Comparator<OnlinePlayer> BY_SERVER_THEN_NAME =
            Comparator.comparing(OnlinePlayer::server).thenComparing(BY_NAME);

    private final String localServer;
    private final Clock clock;
    private final long livenessMillis;
    private final Supplier<NameCase> names;
    private final Predicate<String> sharedName;
    private final ConcurrentHashMap<UUID, PlayerRef> local = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, PresenceTraits> localTraits = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Remote> remotes = new ConcurrentHashMap<>();

    public NetworkRoster(String localServer, Clock clock, Duration livenessWindow, Supplier<NameCase> names) {
        this(localServer, clock, livenessWindow, names, name -> true);
    }

    public NetworkRoster(
            String localServer,
            Clock clock,
            Duration livenessWindow,
            Supplier<NameCase> names,
            Predicate<String> sharedName) {
        this.localServer = Objects.requireNonNull(localServer, "localServer");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.names = Objects.requireNonNull(names, "names");
        this.sharedName = Objects.requireNonNull(sharedName, "sharedName");
        Objects.requireNonNull(livenessWindow, "livenessWindow");
        if (localServer.isBlank()) {
            throw new IllegalArgumentException("localServer must not be blank");
        }
        if (livenessWindow.isNegative() || livenessWindow.isZero()) {
            throw new IllegalArgumentException("livenessWindow must be positive: " + livenessWindow);
        }
        this.livenessMillis = livenessWindow.toMillis();
    }

    @Override
    public String localServer() {
        return localServer;
    }

    @Override
    public boolean isLive(String server) {
        Objects.requireNonNull(server, "server");
        if (server.equals(localServer)) {
            return true;
        }
        Remote remote = remotes.get(server);
        return remote != null && !expired(remote, clock.millis());
    }

    @Override
    public Optional<OnlinePlayer> find(UUID player) {
        Objects.requireNonNull(player, "player");
        PlayerRef here = local.get(player);
        if (here != null) {
            return Optional.of(new OnlinePlayer(here, localServer));
        }
        @Nullable Placed best = winner(player, clock.millis());
        return best == null ? Optional.empty() : Optional.of(best.presence());
    }

    private @Nullable Placed winner(UUID player, long now) {
        @Nullable Placed best = null;
        for (Map.Entry<String, Remote> entry : remotes.entrySet()) {
            Remote remote = entry.getValue();
            Entry member = remote.entries().get(player);
            if (member == null || !member.present() || expired(remote, now)) {
                continue;
            }
            Placed candidate = new Placed(member, entry.getKey());
            if (best == null || candidate.beats(best)) {
                best = candidate;
            }
        }
        return best;
    }

    @Override
    public Optional<PresenceTraits> traits(UUID player) {
        Objects.requireNonNull(player, "player");
        if (local.containsKey(player)) {
            return Optional.of(localTraits.getOrDefault(player, PresenceTraits.PLAIN));
        }
        @Nullable Placed best = winner(player, clock.millis());
        return best == null ? Optional.empty() : Optional.of(best.entry().traits());
    }

    @Override
    public Optional<String> cameFrom(UUID player, Duration within) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(within, "within");
        long now = clock.millis();
        @Nullable String latest = null;
        long latestSince = Long.MIN_VALUE;
        for (Map.Entry<String, Remote> entry : remotes.entrySet()) {
            Remote remote = entry.getValue();
            Entry member = remote.entries().get(player);
            if (member == null || expired(remote, now)) {
                continue;
            }
            boolean counts = member.present() || now - member.sinceMillis() <= within.toMillis();
            if (counts && member.sinceMillis() >= latestSince) {
                latest = entry.getKey();
                latestSince = member.sinceMillis();
            }
        }
        return Optional.ofNullable(latest);
    }

    @Override
    public Optional<OnlinePlayer> findByName(String name) {
        return resolve(name).found();
    }

    @Override
    public NameMatch matchByName(String name) {
        return resolve(name).match();
    }

    private Resolved resolve(String name) {
        Objects.requireNonNull(name, "name");
        String wanted = name.strip();
        if (wanted.isEmpty()) {
            return Resolved.NOBODY;
        }
        List<OnlinePlayer> locals = local.values().stream()
                .map(player -> new OnlinePlayer(player, localServer))
                .toList();
        List<OnlinePlayer> remotes = remoteWinners();
        if (names.get() == NameCase.INSENSITIVE) {
            Resolved here = pickByName(locals, wanted);
            boolean heldHere = locals.stream()
                    .anyMatch(presence -> presence.player().name().equalsIgnoreCase(wanted));
            return here.found().isPresent() || heldHere ? here : pickByName(remotes, wanted);
        }
        for (List<OnlinePlayer> where : List.of(locals, remotes)) {
            for (OnlinePlayer presence : where) {
                if (presence.player().name().equals(wanted)) {
                    return Resolved.of(presence);
                }
            }
        }
        Map<UUID, PlayerRef> variants = new java.util.LinkedHashMap<>();
        for (List<OnlinePlayer> where : List.of(locals, remotes)) {
            for (OnlinePlayer presence : where) {
                if (presence.player().name().equalsIgnoreCase(wanted)) {
                    variants.putIfAbsent(presence.player().uuid(), presence.player());
                }
            }
        }
        if (variants.size() > 1) {
            return new Resolved(Optional.empty(), NameMatch.ambiguous(wanted, variants.values()));
        }
        if (variants.size() == 1 && !sharedName.test(wanted)) {
            PlayerRef lone = variants.values().iterator().next();
            for (List<OnlinePlayer> where : List.of(locals, remotes)) {
                for (OnlinePlayer presence : where) {
                    if (presence.player().equals(lone)) {
                        return Resolved.of(presence);
                    }
                }
            }
        }
        return Resolved.NOBODY;
    }

    private record Resolved(Optional<OnlinePlayer> found, NameMatch match) {

        static final Resolved NOBODY = new Resolved(Optional.empty(), NameMatch.unknown());

        static Resolved of(OnlinePlayer presence) {
            return new Resolved(Optional.of(presence), NameMatch.found(presence.player()));
        }
    }

    @Override
    public List<OnlinePlayer> onServer(String server) {
        Objects.requireNonNull(server, "server");
        List<OnlinePlayer> found = new ArrayList<>();
        for (OnlinePlayer presence : online()) {
            if (presence.server().equals(server)) {
                found.add(presence);
            }
        }
        return List.copyOf(found);
    }

    @Override
    public List<OnlinePlayer> online() {
        List<OnlinePlayer> all = new ArrayList<>(remoteWinners());
        for (PlayerRef player : local.values()) {
            all.add(new OnlinePlayer(player, localServer));
        }
        all.sort(BY_SERVER_THEN_NAME);
        return List.copyOf(all);
    }

    void addLocal(PlayerRef player, PresenceTraits traits) {
        localTraits.put(player.uuid(), traits);
        local.put(player.uuid(), player);
    }

    void removeLocal(UUID player) {
        local.remove(player);
        localTraits.remove(player);
    }

    @Nullable PlayerRef local(UUID player) {
        return local.get(player);
    }

    boolean retraitLocal(UUID player, PresenceTraits traits) {
        if (!local.containsKey(player)) {
            return false;
        }
        return !traits.equals(localTraits.put(player, traits));
    }

    List<RosterMember> localMembers() {
        List<RosterMember> members = new ArrayList<>(local.size());
        for (PlayerRef player : local.values()) {
            members.add(new RosterMember(player, localTraits.getOrDefault(player.uuid(), PresenceTraits.PLAIN)));
        }
        members.sort(Comparator.comparing(member -> member.player().name().toLowerCase(Locale.ROOT)));
        return List.copyOf(members);
    }

    boolean applyJoin(String origin, RosterStamp stamp, PlayerRef player, PresenceTraits traits) {
        return !apply(
                        origin,
                        stamp,
                        (remote, now) -> delta(remote, stamp, new Entry(player, stamp.sequence(), true, now, traits)))
                .isEmpty();
    }

    void applyLeave(String origin, RosterStamp stamp, PlayerRef player) {
        apply(
                origin,
                stamp,
                (remote, now) ->
                        delta(remote, stamp, new Entry(player, stamp.sequence(), false, now, PresenceTraits.PLAIN)));
    }

    List<PlayerRef> applyRoster(String origin, RosterStamp stamp, Collection<RosterMember> players) {
        return apply(origin, stamp, (remote, now) -> roster(remote, stamp, players, now));
    }

    void heardFrom(String origin) {
        long now = clock.millis();
        remotes.computeIfPresent(
                origin,
                (key, remote) -> expired(remote, now) || now - remote.framedMillis() > livenessMillis
                        ? remote
                        : remote.pingedAt(now));
    }

    boolean hasRoster(String origin) {
        return remotes.containsKey(origin);
    }

    void expire() {
        long now = clock.millis();
        for (String origin : remotes.keySet()) {
            remotes.computeIfPresent(origin, (key, remote) -> expired(remote, now) ? null : remote);
        }
    }

    private List<PlayerRef> apply(String origin, RosterStamp stamp, Change change) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(stamp, "stamp");
        if (origin.equals(localServer)) {
            return List.of();
        }
        List<PlayerRef> added = new ArrayList<>();
        long now = clock.millis();
        remotes.compute(origin, (key, current) -> {
            Remote base;
            if (current == null || expired(current, now) || stamp.session() > current.session()) {
                base = Remote.fresh(stamp.session(), now);
            } else if (stamp.session() < current.session()) {
                return current;
            } else {
                base = current;
            }
            Remote next = change.next(base, now);
            if (next == null) {
                return base.framedAt(now);
            }
            added.clear();
            for (Entry entry : next.entries().values()) {
                Entry before = base.entries().get(entry.player().uuid());
                if (entry.present() && (before == null || !before.present())) {
                    added.add(entry.player());
                }
            }
            return next.framedAt(now);
        });
        return List.copyOf(added);
    }

    private static @Nullable Remote delta(Remote remote, RosterStamp stamp, Entry entry) {
        Entry current = remote.entries().get(entry.player().uuid());
        if (stamp.sequence() <= remote.rosterSequence()
                || (current != null && stamp.sequence() <= current.sequence())) {
            return null;
        }
        Map<UUID, Entry> entries = new HashMap<>(remote.entries());
        Entry placed =
                current != null && current.present() && entry.present() ? entry.since(current.sinceMillis()) : entry;
        entries.put(entry.player().uuid(), placed);
        return remote.with(remote.rosterSequence(), entries);
    }

    private static @Nullable Remote roster(
            Remote remote, RosterStamp stamp, Collection<RosterMember> players, long now) {
        if (stamp.sequence() <= remote.rosterSequence()) {
            return null;
        }
        Map<UUID, Entry> entries = new HashMap<>();
        for (Entry entry : remote.entries().values()) {
            if (entry.sequence() > stamp.sequence()) {
                entries.put(entry.player().uuid(), entry);
            }
        }
        for (RosterMember member : players) {
            PlayerRef player = member.player();
            if (entries.containsKey(player.uuid())) {
                continue;
            }
            Entry kept = remote.entries().get(player.uuid());
            long since = kept != null && kept.present() ? kept.sinceMillis() : now;
            entries.put(player.uuid(), new Entry(player, stamp.sequence(), true, since, member.traits()));
        }
        return remote.with(stamp.sequence(), entries);
    }

    private List<OnlinePlayer> remoteWinners() {
        long now = clock.millis();
        Map<UUID, Placed> best = new HashMap<>();
        for (Map.Entry<String, Remote> entry : remotes.entrySet()) {
            Remote remote = entry.getValue();
            if (expired(remote, now)) {
                continue;
            }
            for (Entry member : remote.entries().values()) {
                UUID id = member.player().uuid();
                if (!member.present() || local.containsKey(id)) {
                    continue;
                }
                Placed candidate = new Placed(member, entry.getKey());
                best.merge(id, candidate, (current, offered) -> offered.beats(current) ? offered : current);
            }
        }
        List<OnlinePlayer> winners = new ArrayList<>(best.size());
        for (Placed placed : best.values()) {
            winners.add(placed.presence());
        }
        return winners;
    }

    private boolean expired(Remote remote, long now) {
        return now - remote.heardMillis() > livenessMillis;
    }

    private static Resolved pickByName(List<OnlinePlayer> candidates, String wanted) {
        OnlinePlayer caseless = null;
        Map<UUID, PlayerRef> variants = new java.util.LinkedHashMap<>();
        for (OnlinePlayer presence : candidates) {
            String name = presence.player().name();
            if (name.equals(wanted)) {
                return Resolved.of(presence);
            }
            if (name.equalsIgnoreCase(wanted)) {
                variants.putIfAbsent(presence.player().uuid(), presence.player());
                caseless = presence;
            }
        }
        if (variants.size() > 1) {
            return new Resolved(Optional.empty(), NameMatch.ambiguous(wanted, variants.values()));
        }
        return caseless == null ? Resolved.NOBODY : Resolved.of(caseless);
    }

    @FunctionalInterface
    private interface Change {

        @Nullable Remote next(Remote base, long now);
    }

    private record Entry(PlayerRef player, long sequence, boolean present, long sinceMillis, PresenceTraits traits) {

        Entry since(long arrivedMillis) {
            return new Entry(player, sequence, present, arrivedMillis, traits);
        }
    }

    private record Placed(Entry entry, String server) {

        boolean beats(Placed other) {
            if (entry.sinceMillis() != other.entry.sinceMillis()) {
                return entry.sinceMillis() > other.entry.sinceMillis();
            }
            return server.compareTo(other.server) < 0;
        }

        OnlinePlayer presence() {
            return new OnlinePlayer(entry.player(), server);
        }
    }

    private record Remote(
            long session, long rosterSequence, long heardMillis, long framedMillis, Map<UUID, Entry> entries) {

        static Remote fresh(long session, long now) {
            return new Remote(session, Long.MIN_VALUE, now, now, Map.of());
        }

        Remote with(long nextRosterSequence, Map<UUID, Entry> nextEntries) {
            return new Remote(session, nextRosterSequence, heardMillis, framedMillis, Map.copyOf(nextEntries));
        }

        Remote framedAt(long now) {
            return new Remote(
                    session, rosterSequence, Math.max(heardMillis, now), Math.max(framedMillis, now), entries);
        }

        Remote pingedAt(long now) {
            return new Remote(session, rosterSequence, Math.max(heardMillis, now), framedMillis, entries);
        }
    }
}
