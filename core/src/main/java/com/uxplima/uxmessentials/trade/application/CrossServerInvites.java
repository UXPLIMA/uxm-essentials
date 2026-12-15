package com.uxplima.uxmessentials.trade.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeBus;
import com.uxplima.uxmessentials.trade.application.port.TradePresence;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CrossServerInvites {

    public static final UUID UNRESOLVED = new UUID(0L, 0L);

    public static final Duration ANSWER_GRACE = Duration.ofSeconds(5);

    record Outgoing(
            TradeId tradeId,
            PlayerRef inviter,
            String targetName,
            Instant sentAt,
            Instant cooldownStamp,
            @Nullable PlayerRef target,
            Set<String> notFoundFrom) {

        Outgoing {
            notFoundFrom = Set.copyOf(notFoundFrom);
        }

        boolean delivered() {
            return target != null;
        }

        Outgoing deliveredTo(PlayerRef found) {
            return new Outgoing(tradeId, inviter, targetName, sentAt, cooldownStamp, found, notFoundFrom);
        }

        Outgoing notFoundOn(String server) {
            Set<String> servers = new HashSet<>(notFoundFrom);
            servers.add(server);
            return new Outgoing(tradeId, inviter, targetName, sentAt, cooldownStamp, target, servers);
        }
    }

    private enum Ending {
        OPENED,
        CLOSED
    }

    private record Tombstone(Ending ending, Instant until) {}

    public record Incoming(
            TradeId tradeId, PlayerRef inviter, PlayerRef target, String inviterServer, Instant receivedAt) {

        public Incoming {
            Objects.requireNonNull(tradeId, "tradeId");
            Objects.requireNonNull(inviter, "inviter");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(inviterServer, "inviterServer");
            Objects.requireNonNull(receivedAt, "receivedAt");
        }
    }

    private record Awaiting(Incoming invite, Instant acceptedAt) {}

    public sealed interface Reply {

        PlayerRef inviter();
    }

    public record Accepted(TradeId tradeId, PlayerRef inviter, PlayerRef target, String targetServer)
            implements Reply {}

    public record AcceptedWhileBusy(PlayerRef inviter, PlayerRef target) implements Reply {}

    public record Denied(PlayerRef inviter, PlayerRef target) implements Reply {}

    public record Busy(PlayerRef inviter, PlayerRef target) implements Reply {}

    public record NotFound(PlayerRef inviter, String targetName) implements Reply {}

    public record Expired(PlayerRef inviter, String targetName) implements Reply {}

    public record TimedOut(PlayerRef inviter, String targetName) implements Reply {}

    public record CalledOff(PlayerRef inviter, PlayerRef target) implements Reply {}

    public enum Status {
        MATCHED,
        EXPIRED,
        NONE,
        TRADING
    }

    public record Answer(Status status, @Nullable Incoming invite) {

        public Answer {
            Objects.requireNonNull(status, "status");
        }
    }

    private final TradeBus bus;
    private final TradePresence presence;
    private final Supplier<Set<String>> livePeers;
    private final TradeCooldown cooldown;
    private final Clock clock;
    private final Duration ttl;
    private final ConcurrentHashMap<TradeId, Outgoing> outgoing = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<TradeId, Tombstone> tombstones = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<UUID, Incoming>> incomingByTarget =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<TradeId, Awaiting> awaitingOpen = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<TradeId, Instant> seenInvites = new ConcurrentHashMap<>();

    public CrossServerInvites(
            TradeBus bus,
            TradePresence presence,
            Supplier<Set<String>> livePeers,
            TradeCooldown cooldown,
            Clock clock,
            Duration ttl) {
        this.bus = Objects.requireNonNull(bus, "bus");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.livePeers = Objects.requireNonNull(livePeers, "livePeers");
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.ttl = Objects.requireNonNull(ttl, "ttl");
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("invite ttl must be positive: " + ttl);
        }
    }

    public List<Duration> deadlines() {
        return List.of(ttl, ttl.plus(ANSWER_GRACE));
    }

    public TradeId invite(PlayerRef inviter, String targetName) {
        Objects.requireNonNull(inviter, "inviter");
        Objects.requireNonNull(targetName, "targetName");
        for (Outgoing previous : List.copyOf(outgoing.values())) {
            if (previous.inviter().equals(inviter)
                    && previous.targetName().equalsIgnoreCase(targetName)
                    && outgoing.remove(previous.tradeId()) != null) {
                bury(previous.tradeId(), Ending.CLOSED);
            }
        }
        TradeId id = TradeId.newId();
        Instant stamp = cooldown.stamp(inviter.uuid());
        outgoing.put(id, new Outgoing(id, inviter, targetName, clock.instant(), stamp, null, Set.of()));
        bus.send(new TradeSignal(
                id, TradeSignalType.INVITE, inviter, new PlayerRef(UNRESOLVED, targetName), bus.localServer()));
        return id;
    }

    public Optional<Reply> onReply(TradeSignal signal) {
        Objects.requireNonNull(signal, "signal");
        TradeSignalType type = signal.type();
        if (type != TradeSignalType.DELIVERED
                && type != TradeSignalType.ACCEPT
                && type != TradeSignalType.DECLINE
                && type != TradeSignalType.BUSY
                && type != TradeSignalType.NOT_FOUND) {
            return Optional.empty();
        }
        Tombstone settled = tombstone(signal.tradeId());
        if (settled != null) {
            if (settled.ending() == Ending.CLOSED
                    && (type == TradeSignalType.DELIVERED || type == TradeSignalType.ACCEPT)) {
                withdraw(signal.tradeId(), signal.to(), signal.from());
            }
            return Optional.empty();
        }
        return switch (type) {
            case DELIVERED -> {
                outgoing.computeIfPresent(
                        signal.tradeId(), (id, sent) -> sent.delivered() ? sent : sent.deliveredTo(signal.from()));
                yield Optional.empty();
            }
            case ACCEPT -> accepted(signal);
            case DECLINE -> settle(signal.tradeId(), false).map(sent -> new Denied(sent.inviter(), signal.from()));
            case BUSY -> settle(signal.tradeId(), true).map(sent -> new Busy(sent.inviter(), signal.from()));
            default -> notFound(signal.tradeId(), signal.originServer());
        };
    }

    public void opened(Accepted accepted) {
        Objects.requireNonNull(accepted, "accepted");
        bus.send(new TradeSignal(
                accepted.tradeId(), TradeSignalType.OPENED, accepted.inviter(), accepted.target(), bus.localServer()));
    }

    public List<Reply> expire() {
        Instant now = clock.instant();
        prune(now);
        List<Reply> settled = new ArrayList<>();
        for (TradeId id : List.copyOf(outgoing.keySet())) {
            AtomicReference<@Nullable Outgoing> due = new AtomicReference<>();
            outgoing.computeIfPresent(id, (key, sent) -> {
                Instant deadline = sent.sentAt().plus(sent.delivered() ? ttl.plus(ANSWER_GRACE) : ttl);
                if (now.isBefore(deadline)) {
                    return sent;
                }
                due.set(sent);
                return null;
            });
            Outgoing sent = due.get();
            if (sent == null) {
                continue;
            }
            bury(id, Ending.CLOSED);
            PlayerRef target = sent.target();
            if (target != null) {
                withdraw(id, sent.inviter(), target);
                settled.add(new Expired(sent.inviter(), sent.targetName()));
            } else {
                cooldown.release(sent.inviter().uuid(), sent.cooldownStamp());
                settled.add(
                        sent.notFoundFrom().isEmpty()
                                ? new TimedOut(sent.inviter(), sent.targetName())
                                : new NotFound(sent.inviter(), sent.targetName()));
            }
        }
        return settled;
    }

    private void prune(Instant now) {
        tombstones.values().removeIf(stone -> !now.isBefore(stone.until()));
        seenInvites.values().removeIf(seen -> !now.isBefore(seen.plus(ttl).plus(ANSWER_GRACE)));
    }

    private Optional<Reply> accepted(TradeSignal signal) {
        Outgoing sent = outgoing.remove(signal.tradeId());
        if (sent == null) {
            return Optional.empty();
        }
        PlayerRef inviter = sent.inviter();
        if (!presence.isOnline(inviter.uuid())) {
            bury(signal.tradeId(), Ending.CLOSED);
            withdraw(signal.tradeId(), inviter, signal.from());
            return Optional.empty();
        }
        if (presence.isTrading(inviter.uuid())) {
            bury(signal.tradeId(), Ending.CLOSED);
            withdraw(signal.tradeId(), inviter, signal.from());
            return Optional.of(new AcceptedWhileBusy(inviter, signal.from()));
        }
        bury(signal.tradeId(), Ending.OPENED);
        return Optional.of(new Accepted(signal.tradeId(), inviter, signal.from(), signal.originServer()));
    }

    private Optional<Outgoing> settle(TradeId id, boolean giveCooldownBack) {
        Outgoing sent = outgoing.remove(id);
        if (sent == null) {
            return Optional.empty();
        }
        bury(id, Ending.CLOSED);
        if (giveCooldownBack) {
            cooldown.release(sent.inviter().uuid(), sent.cooldownStamp());
        }
        return Optional.of(sent);
    }

    private Optional<Reply> notFound(TradeId id, String server) {
        AtomicReference<@Nullable Outgoing> concluded = new AtomicReference<>();
        outgoing.computeIfPresent(id, (key, sent) -> {
            if (sent.delivered()) {
                return sent;
            }
            Outgoing counted = sent.notFoundOn(server);
            Set<String> live = livePeers.get();
            if (!live.isEmpty() && counted.notFoundFrom().containsAll(live)) {
                concluded.set(counted);
                return null;
            }
            return counted;
        });
        Outgoing done = concluded.get();
        if (done == null) {
            return Optional.empty();
        }
        bury(id, Ending.CLOSED);
        cooldown.release(done.inviter().uuid(), done.cooldownStamp());
        return Optional.of(new NotFound(done.inviter(), done.targetName()));
    }

    private void bury(TradeId id, Ending ending) {
        tombstones.put(id, new Tombstone(ending, clock.instant().plus(ttl).plus(ANSWER_GRACE)));
    }

    private @Nullable Tombstone tombstone(TradeId id) {
        Tombstone stone = tombstones.get(id);
        return stone != null && clock.instant().isBefore(stone.until()) ? stone : null;
    }

    private void withdraw(TradeId id, PlayerRef inviter, PlayerRef target) {
        bus.send(new TradeSignal(id, TradeSignalType.ABORT, inviter, target, bus.localServer()));
    }

    public Optional<Incoming> onInvite(TradeSignal invite) {
        Objects.requireNonNull(invite, "invite");
        Instant now = clock.instant();
        prune(now);
        if (seenInvites.putIfAbsent(invite.tradeId(), now) != null) {
            return Optional.empty();
        }
        String name = invite.to().name();
        Optional<PlayerRef> found = presence.onlineByName(name);
        if (found.isEmpty()) {
            answer(invite, TradeSignalType.NOT_FOUND, new PlayerRef(UNRESOLVED, name));
            return Optional.empty();
        }
        PlayerRef target = found.get();
        if (presence.isTrading(target.uuid())) {
            answer(invite, TradeSignalType.BUSY, target);
            return Optional.empty();
        }
        Incoming held = new Incoming(invite.tradeId(), invite.from(), target, invite.originServer(), clock.instant());
        incomingByTarget
                .computeIfAbsent(target.uuid(), key -> new ConcurrentHashMap<>())
                .put(held.inviter().uuid(), held);
        answer(invite, TradeSignalType.DELIVERED, target);
        return Optional.of(held);
    }

    public Answer accept(UUID target, @Nullable String inviterName, Predicate<Incoming> claim) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(claim, "claim");
        if (presence.isTrading(target)) {
            return new Answer(Status.TRADING, null);
        }
        Answer found = take(target, inviterName);
        Incoming chosen = found.invite();
        if (found.status() != Status.MATCHED || chosen == null) {
            return found;
        }
        if (!claim.test(chosen)) {
            incomingByTarget
                    .computeIfAbsent(target, key -> new ConcurrentHashMap<>())
                    .putIfAbsent(chosen.inviter().uuid(), chosen);
            return new Answer(Status.TRADING, null);
        }
        awaitingOpen.put(chosen.tradeId(), new Awaiting(chosen, clock.instant()));
        send(chosen, TradeSignalType.ACCEPT);
        return found;
    }

    public Answer deny(UUID target, @Nullable String inviterName) {
        Objects.requireNonNull(target, "target");
        Answer found = take(target, inviterName);
        Incoming chosen = found.invite();
        if (found.status() == Status.MATCHED && chosen != null) {
            send(chosen, TradeSignalType.DECLINE);
        }
        return found;
    }

    public Optional<Incoming> onOpened(TradeSignal opened) {
        Objects.requireNonNull(opened, "opened");
        Awaiting waiting = awaitingOpen.remove(opened.tradeId());
        return waiting == null ? Optional.empty() : Optional.of(waiting.invite());
    }

    public List<Incoming> expireAccepts() {
        Instant now = clock.instant();
        List<Incoming> abandoned = new ArrayList<>();
        for (TradeId id : List.copyOf(awaitingOpen.keySet())) {
            AtomicReference<@Nullable Awaiting> due = new AtomicReference<>();
            awaitingOpen.computeIfPresent(id, (key, waiting) -> {
                if (now.isBefore(waiting.acceptedAt().plus(ANSWER_GRACE))) {
                    return waiting;
                }
                due.set(waiting);
                return null;
            });
            Awaiting waiting = due.get();
            if (waiting != null) {
                send(waiting.invite(), TradeSignalType.ABORT);
                abandoned.add(waiting.invite());
            }
        }
        return abandoned;
    }

    public Optional<Reply> onAbort(TradeSignal abort) {
        Objects.requireNonNull(abort, "abort");
        TradeId id = abort.tradeId();
        incomingByTarget.computeIfPresent(abort.to().uuid(), (target, waiting) -> {
            waiting.values().removeIf(held -> held.tradeId().equals(id));
            return waiting.isEmpty() ? null : waiting;
        });
        awaitingOpen.remove(id);
        Outgoing sent = outgoing.remove(id);
        if (sent == null) {
            return Optional.empty();
        }
        bury(id, Ending.CLOSED);
        return Optional.of(new CalledOff(sent.inviter(), abort.from()));
    }

    public List<String> pendingInviterNames(UUID target) {
        Objects.requireNonNull(target, "target");
        ConcurrentHashMap<UUID, Incoming> waiting = incomingByTarget.get(target);
        if (waiting == null) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (Incoming held : waiting.values()) {
            if (!expired(held)) {
                names.add(held.inviter().name());
            }
        }
        return names;
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        incomingByTarget.remove(player);
        awaitingOpen
                .values()
                .removeIf(waiting -> waiting.invite().target().uuid().equals(player));
        for (Outgoing sent : List.copyOf(outgoing.values())) {
            if (!sent.inviter().uuid().equals(player) || outgoing.remove(sent.tradeId()) == null) {
                continue;
            }
            bury(sent.tradeId(), Ending.CLOSED);
            PlayerRef target = sent.target();
            if (target != null) {
                withdraw(sent.tradeId(), sent.inviter(), target);
            }
        }
    }

    private Answer take(UUID target, @Nullable String inviterName) {
        ConcurrentHashMap<UUID, Incoming> waiting = incomingByTarget.get(target);
        if (waiting == null) {
            return new Answer(Status.NONE, null);
        }
        Incoming chosen = choose(waiting, inviterName);
        if (chosen == null || !waiting.remove(chosen.inviter().uuid(), chosen)) {
            return new Answer(Status.NONE, null);
        }
        incomingByTarget.computeIfPresent(target, (key, map) -> map.isEmpty() ? null : map);
        return new Answer(expired(chosen) ? Status.EXPIRED : Status.MATCHED, chosen);
    }

    private static @Nullable Incoming choose(Map<UUID, Incoming> waiting, @Nullable String inviterName) {
        Incoming newest = null;
        for (Incoming held : waiting.values()) {
            if (inviterName != null) {
                if (held.inviter().name().equalsIgnoreCase(inviterName)) {
                    return held;
                }
            } else if (newest == null || held.receivedAt().isAfter(newest.receivedAt())) {
                newest = held;
            }
        }
        return newest;
    }

    private void send(Incoming held, TradeSignalType type) {
        bus.send(new TradeSignal(held.tradeId(), type, held.target(), held.inviter(), bus.localServer()));
    }

    private void answer(TradeSignal invite, TradeSignalType type, PlayerRef from) {
        bus.send(new TradeSignal(invite.tradeId(), type, from, invite.from(), bus.localServer()));
    }

    private boolean expired(Incoming held) {
        return Duration.between(held.receivedAt(), clock.instant()).compareTo(ttl) > 0;
    }
}
