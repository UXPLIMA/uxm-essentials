package com.uxplima.uxmessentials.teleport.application;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.RemoteTeleport.Step;
import com.uxplima.uxmessentials.teleport.application.port.RequestRegistry;
import com.uxplima.uxmessentials.teleport.application.port.RequestVisibility;
import com.uxplima.uxmessentials.teleport.application.port.TeleportNetwork;
import com.uxplima.uxmessentials.teleport.domain.CooldownStartPhase;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.RequestId;
import com.uxplima.uxmessentials.teleport.domain.RequestState;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;

public final class CrossServerRequests implements RemoteRequests {

    public static final Duration ANSWER_GRACE = Duration.ofSeconds(5);

    private record Outgoing(
            RequestId id,
            PlayerRef requester,
            PlayerRef target,
            String targetServer,
            RequestDirection direction,
            boolean delivered,
            long order) {

        Outgoing asDelivered() {
            return new Outgoing(id, requester, target, targetServer, direction, true, order);
        }
    }

    private record Awaiting(PlayerRef mover, PlayerRef anchor, String requesterServer) {}

    private enum Ending {
        ANSWERED,
        WITHDRAWN
    }

    private final TeleportNetwork network;
    private final NetworkPresence presence;
    private final PlayerLookup players;
    private final PlayerLocator locator;
    private final RequestRegistry requests;
    private final RequestTeleport requestTeleport;
    private final RequestVisibility visibility;
    private final PlayerHops hops;
    private final TeleportEngine engine;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final TeleportSettings settings;
    private final Scheduler scheduler;
    private final Consumer<PlayerRef> autoAccept;
    private final Logger log;

    private final Map<RequestId, Outgoing> outgoing = new ConcurrentHashMap<>();
    private final Map<RequestId, Ending> ended = new ConcurrentHashMap<>();
    private final Map<RequestId, String> incoming = new ConcurrentHashMap<>();
    private final Set<RequestId> received = ConcurrentHashMap.newKeySet();
    private final Set<RequestId> remote = ConcurrentHashMap.newKeySet();
    private final Map<RequestId, Awaiting> awaiting = new ConcurrentHashMap<>();
    private final AtomicLong sentOrder = new AtomicLong();

    public CrossServerRequests(
            TeleportNetwork network,
            NetworkPresence presence,
            PlayerLookup players,
            PlayerLocator locator,
            RequestRegistry requests,
            RequestTeleport requestTeleport,
            RequestVisibility visibility,
            PlayerHops hops,
            TeleportEngine engine,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            Scheduler scheduler,
            Consumer<PlayerRef> autoAccept,
            Logger log) {
        this.network = Objects.requireNonNull(network, "network");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.players = Objects.requireNonNull(players, "players");
        this.locator = Objects.requireNonNull(locator, "locator");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.requestTeleport = Objects.requireNonNull(requestTeleport, "requestTeleport");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.hops = Objects.requireNonNull(hops, "hops");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.autoAccept = Objects.requireNonNull(autoAccept, "autoAccept");
        this.log = Objects.requireNonNull(log, "log");
    }

    public boolean enabled() {
        return hops.enabled();
    }

    public void request(PlayerRef requester, String targetName, RequestDirection direction) {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(direction, "direction");
        Optional<OnlinePlayer> found = presence.findByName(targetName)
                .filter(where -> !where.server().equals(network.localServer()))
                .filter(where -> presence.isLive(where.server()));
        if (found.isEmpty() || !enabled()) {
            notifier.send(
                    requester,
                    presence.matchByName(targetName)
                            .miss(TeleportError.TARGET_OFFLINE.messageKey(), Map.of("player", targetName)));
            return;
        }
        PlayerRef target = found.get().player();
        String server = found.get().server();
        if (requestTeleport.refuseRequester(requester, target).isPresent()) {
            return;
        }
        if (settings.singleRequestDisplace()) {
            outgoing.values().stream()
                    .filter(earlier -> earlier.requester().equals(requester)
                            && earlier.target().equals(target))
                    .forEach(earlier -> {
                        if (outgoing.remove(earlier.id(), earlier)) {
                            end(earlier.id(), Ending.WITHDRAWN);
                            answer(earlier.targetServer(), earlier.id(), Step.WITHDRAWN, requester);
                        }
                    });
        }
        RequestId id = RequestId.random();
        Duration ttl = settings.requestTtl();
        outgoing.put(id, new Outgoing(id, requester, target, server, direction, false, sentOrder.incrementAndGet()));
        network.send(new RemoteTeleport.Request(
                network.localServer(), id, requester, target, server, direction, visibility.seeLevel(requester), ttl));
        later(ANSWER_GRACE, () -> giveUpUndelivered(id));
        later(ttl.plus(ANSWER_GRACE), () -> lapse(id));
    }

    public void onMessage(RemoteTeleport message) {
        Objects.requireNonNull(message, "message");
        switch (message) {
            case RemoteTeleport.Request request -> onRequest(request);
            case RemoteTeleport.Answer answer -> onAnswer(answer);
            case RemoteTeleport.StaffMove staff -> {}
        }
    }

    @Override
    public boolean isRemote(RequestId id) {
        return remote.contains(id);
    }

    @Override
    public void accepted(TeleportRequest request) {
        String requesterServer = incoming.remove(request.id());
        if (requesterServer == null) {
            return;
        }
        if (request.direction() == RequestDirection.TO_REQUESTER) {
            awaiting.put(request.id(), new Awaiting(request.target(), request.requester(), requesterServer));
            later(ANSWER_GRACE, () -> abandon(request.id()));
        }
        answer(requesterServer, request.id(), Step.ACCEPTED, request.target());
    }

    @Override
    public void denied(TeleportRequest request) {
        String requesterServer = incoming.remove(request.id());
        if (requesterServer != null) {
            answer(requesterServer, request.id(), Step.DENIED, request.target());
        }
    }

    @Override
    public void expired(TeleportRequest request) {
        String requesterServer = incoming.remove(request.id());
        if (requesterServer != null) {
            answer(requesterServer, request.id(), Step.EXPIRED, request.target());
        }
    }

    @Override
    public boolean cancelOutgoing(PlayerRef requester) {
        Objects.requireNonNull(requester, "requester");
        Optional<Outgoing> open = outgoing.values().stream()
                .filter(sent -> sent.requester().equals(requester))
                .min(java.util.Comparator.comparingLong(Outgoing::order));
        if (open.isEmpty() || !outgoing.remove(open.get().id(), open.get())) {
            return false;
        }
        Outgoing sent = open.get();
        end(sent.id(), Ending.WITHDRAWN);
        notifier.send(
                requester,
                TeleportMessageKey.TPA_CANCELLED,
                Map.of("player", sent.target().name()));
        answer(sent.targetServer(), sent.id(), Step.WITHDRAWN, requester);
        return true;
    }

    private void onRequest(RemoteTeleport.Request request) {
        if (!request.targetServer().equals(network.localServer()) || !received.add(request.id())) {
            return;
        }
        later(request.ttl().plus(ANSWER_GRACE), () -> received.remove(request.id()));
        PlayerRef target = request.target();
        if (!players.isOnline(target.uuid())) {
            answer(request.fromServer(), request.id(), Step.OFFLINE, target);
            return;
        }
        Runnable gone = () -> answer(request.fromServer(), request.id(), Step.OFFLINE, target);
        try {
            scheduler.onEntity(target, () -> receive(request), gone);
        } catch (RuntimeException unscheduled) {
            gone.run();
        }
    }

    private void receive(RemoteTeleport.Request request) {
        PlayerRef requester = request.requester();
        PlayerRef target = request.target();
        if (visibility.hides(target, requester, request.seeLevel())) {
            answer(request.fromServer(), request.id(), Step.OFFLINE, target);
            return;
        }
        Optional<TeleportError> declined = requestTeleport.targetRefusal(requester, target);
        if (declined.isPresent()) {
            Step step = declined.get() == TeleportError.TARGET_TOGGLED_OFF ? Step.TOGGLED_OFF : Step.BLOCKED;
            answer(request.fromServer(), request.id(), step, target);
            return;
        }
        remote.add(request.id());
        later(request.ttl().plus(ANSWER_GRACE).plus(ANSWER_GRACE), () -> remote.remove(request.id()));
        incoming.put(request.id(), request.fromServer());
        requestTeleport.receive(request.id(), requester, target, request.direction(), request.ttl());
        answer(request.fromServer(), request.id(), Step.DELIVERED, target);
        later(request.ttl().plus(ANSWER_GRACE), () -> incoming.remove(request.id()));
        autoAccept.accept(target);
    }

    private void withdraw(RequestId id) {
        Awaiting accepted = awaiting.remove(id);
        if (accepted != null) {
            tellUnreachable(accepted.mover(), accepted.anchor());
            return;
        }
        if (incoming.remove(id) == null) {
            return;
        }
        requests.byId(id)
                .filter(request -> request.phase() == RequestState.Phase.PENDING)
                .ifPresent(request -> {
                    requests.remove(id);
                    events.publish(request.cancel().event());
                });
    }

    private void proceed(RequestId id, String requesterServer) {
        Awaiting accepted = awaiting.remove(id);
        if (accepted != null) {
            moveAccepted(accepted.mover(), accepted.anchor(), requesterServer);
        }
    }

    private void abandon(RequestId id) {
        Awaiting accepted = awaiting.remove(id);
        if (accepted != null) {
            tellUnreachable(accepted.mover(), accepted.anchor());
        }
    }

    private void onAnswer(RemoteTeleport.Answer answer) {
        if (!answer.toServer().equals(network.localServer())) {
            return;
        }
        RequestId id = new RequestId(answer.id());
        switch (answer.step()) {
            case WITHDRAWN -> withdraw(id);
            case DELIVERED -> delivered(id, answer);
            case OFFLINE -> conclude(id, sent -> tell(sent, TeleportMessageKey.TPA_TARGET_OFFLINE));
            case TOGGLED_OFF -> conclude(id, sent -> tell(sent, TeleportMessageKey.TPA_TOGGLED_OFF));
            case BLOCKED -> conclude(id, sent -> tell(sent, TeleportMessageKey.TPA_BLOCKED));
            case DENIED -> conclude(id, sent -> tell(sent, TeleportMessageKey.TPA_DENIED_REMOTE));
            case EXPIRED -> conclude(id, sent -> tell(sent, TeleportMessageKey.TPA_EXPIRED));
            case ACCEPTED -> accepted(id, answer);
            case PROCEED -> proceed(id, answer.detail());
            case MOVED, SENT, REFUSED, SUBJECT_OFFLINE, DESTINATION_OFFLINE -> {}
        }
    }

    private void delivered(RequestId id, RemoteTeleport.Answer answer) {
        Outgoing sent = outgoing.get(id);
        if (sent == null) {
            if (ended.get(id) == Ending.WITHDRAWN) {
                answer(answer.fromServer(), id, Step.WITHDRAWN, answer.about());
            }
            return;
        }
        if (!sent.delivered() && outgoing.replace(id, sent, sent.asDelivered())) {
            opened(sent);
        }
    }

    private void opened(Outgoing sent) {
        tell(sent, TeleportMessageKey.TPA_SENT);
        engine.stampForPhase(sent.requester(), CooldownStartPhase.REQUEST);
    }

    private void accepted(RequestId id, RemoteTeleport.Answer answer) {
        Outgoing sent = outgoing.remove(id);
        if (sent == null) {
            if (ended.get(id) == Ending.WITHDRAWN) {
                answer(answer.fromServer(), id, Step.WITHDRAWN, answer.about());
            }
            return;
        }
        end(id, Ending.ANSWERED);
        if (!sent.delivered()) {
            opened(sent);
        }
        tell(sent, TeleportMessageKey.TPA_ACCEPTED);
        if (sent.direction() == RequestDirection.TO_TARGET) {
            moveAccepted(sent.requester(), sent.target(), sent.targetServer());
            return;
        }
        Optional<OnlinePlayer> requesterNow = live(sent.requester());
        if (requesterNow.isPresent()) {
            answer(
                    sent.targetServer(),
                    id,
                    Step.PROCEED,
                    sent.requester(),
                    requesterNow.get().server());
        } else {
            answer(sent.targetServer(), id, Step.WITHDRAWN, sent.requester());
        }
    }

    private void conclude(RequestId id, Consumer<Outgoing> outcome) {
        Outgoing sent = outgoing.remove(id);
        if (sent == null) {
            return;
        }
        end(id, Ending.ANSWERED);
        outcome.accept(sent);
    }

    private void giveUpUndelivered(RequestId id) {
        Outgoing sent = outgoing.get(id);
        if (sent == null || sent.delivered() || !outgoing.remove(id, sent)) {
            return;
        }
        end(id, Ending.WITHDRAWN);
        tell(sent, TeleportMessageKey.TPA_TARGET_OFFLINE);
        answer(sent.targetServer(), id, Step.WITHDRAWN, sent.requester());
    }

    private void lapse(RequestId id) {
        Outgoing sent = outgoing.remove(id);
        if (sent == null) {
            return;
        }
        end(id, Ending.WITHDRAWN);
        tell(sent, TeleportMessageKey.TPA_EXPIRED);
        answer(sent.targetServer(), id, Step.WITHDRAWN, sent.requester());
    }

    private void moveAccepted(PlayerRef mover, PlayerRef anchor, String server) {
        if (!enabled()) {
            return;
        }
        offTick(() -> {
            if (!players.isOnline(mover.uuid()) || !hops.admit(mover, HopKind.PLAYER_REQUEST, anchor, server)) {
                return;
            }
            engine.stampForPhase(mover, CooldownStartPhase.ACCEPT);
            scheduler.onEntity(
                    mover,
                    () -> engine.beginHopWarmup(
                            mover,
                            TeleportKind.REQUEST,
                            () -> offTick(() -> {
                                if (players.isOnline(mover.uuid())) {
                                    toAnchor(mover, anchor);
                                }
                            })));
        });
    }

    private void toAnchor(PlayerRef mover, PlayerRef anchor) {
        Optional<OnlinePlayer> where = live(anchor);
        if (where.isEmpty()) {
            tellUnreachable(mover, anchor);
            return;
        }
        if (!where.get().server().equals(network.localServer())) {
            hops.send(mover, HopKind.PLAYER_REQUEST, anchor, where.get().server());
            return;
        }
        Runnable missed = () -> tellUnreachable(mover, anchor);
        try {
            scheduler.onEntity(
                    anchor,
                    () -> {
                        Optional<Position> standing = locator.locate(anchor);
                        if (standing.isEmpty()) {
                            missed.run();
                            return;
                        }
                        try {
                            scheduler.onEntity(
                                    mover,
                                    () -> engine.arriveImmediately(
                                            mover,
                                            Destination.at(standing.get()),
                                            TeleportKind.REQUEST,
                                            () -> {},
                                            missed),
                                    missed);
                        } catch (RuntimeException unscheduled) {
                            missed.run();
                        }
                    },
                    missed);
        } catch (RuntimeException unscheduled) {
            missed.run();
        }
    }

    private Optional<OnlinePlayer> live(PlayerRef player) {
        return presence.find(player.uuid())
                .filter(where -> where.server().equals(network.localServer()) || presence.isLive(where.server()));
    }

    private void tellUnreachable(PlayerRef mover, PlayerRef anchor) {
        notifier.send(mover, TeleportMessageKey.CROSS_SERVER_FAILED, Map.of("player", anchor.name()));
    }

    private void tell(Outgoing sent, TeleportMessageKey key) {
        notifier.send(sent.requester(), key, Map.of("player", sent.target().name()));
    }

    private void answer(String toServer, RequestId id, Step step, PlayerRef about) {
        answer(toServer, id, step, about, "");
    }

    private void answer(String toServer, RequestId id, Step step, PlayerRef about, String detail) {
        network.send(new RemoteTeleport.Answer(network.localServer(), id.value(), step, toServer, about, detail));
    }

    private void end(RequestId id, Ending ending) {
        ended.put(id, ending);
        later(settings.requestTtl().plus(ANSWER_GRACE).plus(ANSWER_GRACE), () -> ended.remove(id, ending));
    }

    private void later(Duration delay, Runnable task) {
        try {
            scheduler.asyncAfter(delay, task);
        } catch (RuntimeException refused) {
            log.warn("event=cross_server_tpa_timer_refused reason={}", refused.toString());
        }
    }

    private void offTick(Runnable work) {
        try {
            scheduler.async(work);
        } catch (RuntimeException refused) {
            log.warn("event=cross_server_tpa_async_refused reason={}", refused.toString());
        }
    }
}
