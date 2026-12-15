package com.uxplima.uxmessentials.security.adapter;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.security.adapter.inbound.gui.KeypadActions;
import com.uxplima.uxmessentials.security.adapter.inbound.gui.PinKeypadView;
import com.uxplima.uxmessentials.security.application.AttemptLimiter;
import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.application.SessionCarry;
import com.uxplima.uxmessentials.security.application.VerifyResult;
import com.uxplima.uxmessentials.security.application.port.LockoutBan;
import com.uxplima.uxmessentials.security.application.port.TrustStore;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.SafetyNet;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.security.domain.event.AccountLockedOut;
import com.uxplima.uxmessentials.security.domain.event.VerificationFailed;
import com.uxplima.uxmessentials.security.domain.event.VerificationPassed;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VerificationController implements KeypadActions {

    public static final String PIN_REQUIRED_PERMISSION = EnforcementPermissions.SECURITY_PIN_REQUIRED;

    private final TwoFactorRepository repository;
    private final ProofChecks checks;
    private final TrustStore trustStore;
    private final IpTokens ipHashing;
    private final RelayAddresses relays;
    private final VerificationSessions sessions;
    private final AttemptLimiter limiter;
    private final ReauthState reauthState;
    private final SecurityConfig.JoinVerification config;
    private final PinKeypadView keypad;
    private final TotpPrompt totpPrompt;
    private final FreezeGameMode gameMode;
    private final VerificationFeedback feedback;
    private final LockoutBan lockoutBan;
    private final PinEnrolmentController enrolment;
    private final Permissions permissions;
    private final FreezeHoldingArea holdingArea;
    private final ServerConnector proxy;
    private final DomainEventPublisher events;
    private final SessionCarry carry;
    private final ProxyArrivals arrivals;
    private final String serverId;
    private final NetworkPresence presence;
    private final PlayerLane lane;

    private boolean deferredToLoginPlugin;

    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final Logger log;
    private final Clock clock;

    public VerificationController(
            TwoFactorRepository repository,
            ProofChecks checks,
            TrustStore trustStore,
            VerificationSessions sessions,
            AttemptLimiter limiter,
            ReauthState reauthState,
            SecurityConfig.JoinVerification config,
            PinKeypadView keypad,
            TotpPrompt totpPrompt,
            FreezeGameMode gameMode,
            VerificationFeedback feedback,
            LockoutBan lockoutBan,
            PinEnrolmentController enrolment,
            Permissions permissions,
            FreezeHoldingArea holdingArea,
            ServerConnector proxy,
            IpTokens ipHashing,
            RelayAddresses relays,
            DomainEventPublisher events,
            SessionCarry carry,
            ProxyArrivals arrivals,
            String serverId,
            NetworkPresence presence,
            PlayerLane lane,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink,
            Logger log,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.checks = Objects.requireNonNull(checks, "checks");
        this.trustStore = Objects.requireNonNull(trustStore, "trustStore");
        this.ipHashing = Objects.requireNonNull(ipHashing, "ipHashing");
        this.relays = Objects.requireNonNull(relays, "relays");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.reauthState = Objects.requireNonNull(reauthState, "reauthState");
        this.config = Objects.requireNonNull(config, "config");
        this.keypad = Objects.requireNonNull(keypad, "keypad");
        this.totpPrompt = Objects.requireNonNull(totpPrompt, "totpPrompt");
        this.gameMode = Objects.requireNonNull(gameMode, "gameMode");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.lockoutBan = Objects.requireNonNull(lockoutBan, "lockoutBan");
        this.enrolment = Objects.requireNonNull(enrolment, "enrolment");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.holdingArea = Objects.requireNonNull(holdingArea, "holdingArea");
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.events = Objects.requireNonNull(events, "events");
        this.carry = Objects.requireNonNull(carry, "carry");
        this.arrivals = Objects.requireNonNull(arrivals, "arrivals");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void onJoin(Player player) {
        Objects.requireNonNull(player, "player");
        if (!config.enabled()) {
            return;
        }
        arrivals.joined(player.getUniqueId());
        if (deferredToLoginPlugin) {
            return;
        }
        beginJoinDecision(player);
    }

    private void beginJoinDecision(Player player) {
        PlayerRef ref = BukkitRefs.toRef(player);
        gameMode.restore(player);
        long token = sessions.begin(ref.uuid());
        String ipHash = ipHash(player);
        scheduler.async(() -> guarded(ref, () -> decideJoin(ref, ipHash, token)));
    }

    public void onAuthenticated(Player player) {
        Objects.requireNonNull(player, "player");
        if (!config.enabled()) {
            return;
        }
        beginJoinDecision(player);
    }

    public void deferToLoginPlugin() {
        this.deferredToLoginPlugin = true;
    }

    public void onQuit(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        sessions.clear(viewer.uuid());
        arrivals.left(viewer.uuid());
        if (carry.enabled()) {
            Instant now = clock.instant();
            lane.run(viewer.uuid(), "security_session_release_failed", () -> carry.left(viewer.uuid(), serverId, now));
        }
        enrolment.abandon(viewer.uuid());
        Player live = Bukkit.getPlayer(viewer.uuid());
        if (live != null) {
            gameMode.restore(live);
            holdingArea.release(live);
        }
    }

    private void guarded(PlayerRef ref, Runnable decision) {
        try {
            decision.run();
        } catch (RuntimeException failure) {
            log.error(
                    "event=security_verify_decision_failed player=" + ref.name() + " policy=" + config.safetyNet(),
                    failure);
            sessions.clear(ref.uuid());
            if (config.safetyNet() == SafetyNet.KICK) {
                scheduler.onEntity(ref, () -> kick(ref, SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE));
            }
        }
    }

    public void forceReverify(PlayerRef ref) {
        Objects.requireNonNull(ref, "ref");
        if (!config.enabled()) {
            return;
        }
        long token = sessions.begin(ref.uuid());
        scheduler.async(() -> guarded(ref, () -> forceDecide(ref, token)));
    }

    public void onAccessRevoked(PlayerRef ref) {
        Objects.requireNonNull(ref, "ref");
        switch (config.revokedAccess()) {
            case NOTHING -> {}
            case REVERIFY -> forceReverify(ref);
            case KICK -> scheduler.onEntity(ref, () -> kick(ref, SecurityMessageKey.SECURITY_ACCESS_REVOKED));
        }
    }

    private void forceDecide(PlayerRef ref, long token) {
        TwoFactorRegistration registration = repository.find(ref.uuid()).orElse(null);
        if (registration == null || !registration.hasAnyFactor()) {
            if (permissions.has(ref, PIN_REQUIRED_PERMISSION)) {
                scheduler.onEntity(ref, () -> beginEnrolment(ref, token));
                return;
            }
            sessions.clear(ref.uuid());
            keypad.closeIfAsking(ref);
            return;
        }
        boolean totpEnabled = registration.totpEnabled();
        scheduler.onEntity(ref, () -> beginFreeze(ref, totpEnabled, token));
    }

    @Override
    public void submit(Player player, PlayerRef viewer, String candidate) {
        verifySubmission(player, viewer, candidate, false);
    }

    @Override
    public void requestTotp(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        if (!sessions.isPending(viewer.uuid())) {
            return;
        }
        keypad.suppressNextClose(viewer);
        totpPrompt.prompt(
                player,
                viewer,
                code -> verifySubmission(player, viewer, code, true),
                () -> reopenKeypad(player, viewer));
    }

    private void decideJoin(PlayerRef ref, @Nullable String ipHash, long token) {
        Instant now = clock.instant();
        if (limiter.isLockedOut(ref.uuid(), now)) {
            sessions.clear(ref.uuid());
            scheduler.onEntity(ref, () -> kick(ref, SecurityMessageKey.SECURITY_VERIFY_LOCKED_OUT));
            return;
        }
        TwoFactorRegistration registration = repository.find(ref.uuid()).orElse(null);
        if (registration == null || !registration.hasAnyFactor()) {
            if (permissions.has(ref, PIN_REQUIRED_PERMISSION)) {
                scheduler.onEntity(ref, () -> beginEnrolment(ref, token));
                return;
            }
            sessions.clear(ref.uuid());
            return;
        }
        if (config.trustDevices() && ipHash != null && trustStore.isTrusted(ref.uuid(), ipHash, now)) {
            sessions.clear(ref.uuid());
            return;
        }
        boolean totpEnabled = registration.totpEnabled();
        if (carry.holds(ref.uuid())) {
            var unused = arrivals.arrival(ref.uuid())
                    .thenAccept(arrival -> lane.run(
                            ref.uuid(),
                            "security_verify_decision_failed",
                            () -> guarded(ref, () -> carryOrFreeze(ref, ipHash, token, totpEnabled, arrival))));
            return;
        }
        scheduler.onEntity(ref, () -> beginFreeze(ref, totpEnabled, token));
    }

    private void carryOrFreeze(
            PlayerRef ref, @Nullable String ipHash, long token, boolean totpEnabled, SessionCarry.Arrival arrival) {
        if (!sessions.isPending(ref.uuid(), token)) {
            return;
        }
        boolean carried = carry.carries(
                ref.uuid(),
                serverId,
                arrival,
                Optional.ofNullable(ipHash),
                clock.instant(),
                server -> presence.onServer(server).stream()
                        .anyMatch(online -> online.player().uuid().equals(ref.uuid())));
        if (!carried) {
            scheduler.onEntity(ref, () -> beginFreeze(ref, totpEnabled, token));
            return;
        }
        if (!sessions.isPending(ref.uuid(), token)) {
            carry.left(ref.uuid(), serverId, clock.instant());
            return;
        }
        sessions.clear(ref.uuid());
    }

    private void beginEnrolment(PlayerRef ref, long token) {
        Player live = Bukkit.getPlayer(ref.uuid());
        if (live == null || !live.isOnline()) {
            sessions.clear(ref.uuid());
            return;
        }
        enrolment.begin(live, ref);
        startEntryTimeout(ref, token);
    }

    private void beginFreeze(PlayerRef ref, boolean totpEnabled, long token) {
        Player live = Bukkit.getPlayer(ref.uuid());
        if (live == null || !live.isOnline()) {
            sessions.clear(ref.uuid());
            return;
        }
        enrolment.abandon(ref.uuid());
        gameMode.apply(live);
        holdingArea.hold(live);
        notify(ref, SecurityMessageKey.SECURITY_VERIFY_PROMPT);
        keypad.open(live, ref, totpEnabled);
        feedback.prompt(ref);
        startEntryTimeout(ref, token);
    }

    private void startEntryTimeout(PlayerRef ref, long token) {
        if (!config.hasEntryTimeout()) {
            return;
        }
        scheduler.asyncAfter(config.entryTimeout(), () -> {
            if (!sessions.isPending(ref.uuid(), token)) {
                return;
            }
            sessions.clear(ref.uuid());
            scheduler.onEntity(ref, () -> kick(ref, SecurityMessageKey.SECURITY_VERIFY_TIMED_OUT));
        });
    }

    private void verifySubmission(Player player, PlayerRef viewer, String candidate, boolean reopenOnFailure) {
        OptionalLong token = sessions.token(viewer.uuid());
        if (token.isEmpty()) {
            return;
        }
        scheduler.async(() -> {
            ProofChecks.Checked checked = checks.check(viewer.uuid(), candidate);
            scheduler.onEntity(
                    viewer, () -> applyResult(player, viewer, checked, token.getAsLong(), reopenOnFailure), () -> {
                        if (checked.status() == ProofChecks.Status.LOCKED_NOW) {
                            scheduler.onGlobal(() -> recordLockout(viewer));
                        }
                    });
        });
    }

    private void applyResult(
            Player player, PlayerRef viewer, ProofChecks.Checked checked, long token, boolean reopenOnFailure) {
        boolean pending = sessions.isPending(viewer.uuid(), token);
        boolean lockedNow = checked.status() == ProofChecks.Status.LOCKED_NOW;
        boolean lockedOut = lockedNow
                || (pending
                        && (checked.status() == ProofChecks.Status.ALREADY_LOCKED
                                || limiter.knownLockedOut(viewer.uuid(), clock.instant())));
        if (lockedOut) {
            sessions.clear(viewer.uuid());
            lockOut(viewer, lockedNow);
            return;
        }
        if (!pending) {
            return;
        }
        switch (checked.status()) {
            case PASSED -> succeed(player, viewer, checked.result() == VerifyResult.SUCCESS);
            case WRONG -> fail(player, viewer, new AttemptLimiter.Outcome(false, checked.remaining()), reopenOnFailure);
            case UNAVAILABLE -> {
                notify(viewer, SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE);
                askAgain(player, viewer, reopenOnFailure);
            }
            case BUSY -> askAgain(player, viewer, reopenOnFailure);
            case LOCKED_NOW, ALREADY_LOCKED -> {}
        }
    }

    private void succeed(Player player, PlayerRef viewer, boolean proved) {
        sessions.clear(viewer.uuid());
        gameMode.restore(player);
        reauthState.stamp(viewer.uuid(), clock.instant());
        keypad.closeFor(viewer);
        holdingArea.release(player);
        notify(viewer, SecurityMessageKey.SECURITY_VERIFY_SUCCESS);
        feedback.success(viewer);
        rememberDevice(player, viewer);
        if (proved) {
            events.publish(new VerificationPassed(viewer));
            rememberSession(player, viewer);
        }
        transferOnward(player);
    }

    private void fail(Player player, PlayerRef viewer, AttemptLimiter.Outcome outcome, boolean reopenOnFailure) {
        if (outcome.lockedOut()) {
            sessions.clear(viewer.uuid());
            lockOut(viewer, true);
            return;
        }
        events.publish(new VerificationFailed(viewer, outcome.remaining()));
        notify(
                viewer,
                SecurityMessageKey.SECURITY_VERIFY_FAILED,
                Map.of("remaining", Integer.toString(outcome.remaining())));
        feedback.failure(viewer, outcome.remaining());
        if (reopenOnFailure) {
            reopenKeypad(player, viewer);
        } else {
            keypad.retry(player, viewer);
        }
    }

    private void lockOut(PlayerRef viewer, boolean record) {
        keypad.closeFor(viewer);
        if (record && recordLockout(viewer)) {
            return;
        }
        kick(viewer, SecurityMessageKey.SECURITY_VERIFY_LOCKED_OUT);
    }

    private boolean recordLockout(PlayerRef viewer) {
        boolean banned = config.lockoutBans() && lockoutBan.ban(viewer, config.lockout(), config.lockoutBanReason());
        events.publish(new AccountLockedOut(viewer, config.lockout(), banned));
        return banned;
    }

    private void askAgain(Player player, PlayerRef viewer, boolean reopenOnFailure) {
        if (reopenOnFailure) {
            reopenKeypad(player, viewer);
        } else {
            keypad.retry(player, viewer);
        }
    }

    private void reopenKeypad(Player player, PlayerRef viewer) {
        if (sessions.isPending(viewer.uuid())) {
            keypad.open(player, viewer, true);
        }
    }

    private void transferOnward(Player player) {
        if (!config.hasTransferTarget() || !proxy.isAvailable()) {
            return;
        }
        proxy.connect(player, config.transferTo());
    }

    private void rememberSession(Player player, PlayerRef viewer) {
        if (!carry.enabled()) {
            return;
        }
        Optional<String> ipHash = Optional.ofNullable(ipHash(player));
        Optional<UUID> connection = arrivals.connection(viewer.uuid());
        Instant now = clock.instant();
        lane.run(
                viewer.uuid(),
                "security_session_record_failed",
                () -> carry.proved(viewer.uuid(), serverId, connection, ipHash, now));
    }

    private void rememberDevice(Player player, PlayerRef viewer) {
        if (!config.trustDevices() || config.trustDuration().isZero()) {
            return;
        }
        String ipHash = ipHash(player);
        if (ipHash == null) {
            return;
        }
        Instant until = clock.instant().plus(config.trustDuration());
        scheduler.async(() -> trustStore.trust(viewer.uuid(), ipHash, until));
    }

    private void kick(PlayerRef viewer, SecurityMessageKey key) {
        enrolment.abandon(viewer.uuid());
        Player live = Bukkit.getPlayer(viewer.uuid());
        if (live != null && live.isOnline()) {
            keypad.closeFor(viewer);
            gameMode.restore(live);
            live.kick(render(viewer, key));
        }
    }

    private @Nullable String ipHash(Player player) {
        InetSocketAddress socket = player.getAddress();
        if (socket == null) {
            return null;
        }
        InetAddress address = socket.getAddress();
        if (address == null || relays.isRelay(address.getHostAddress())) {
            return null;
        }
        return ipHashing.tokenFor(address.getHostAddress());
    }

    private void notify(PlayerRef viewer, SecurityMessageKey key) {
        notify(viewer, key, Map.of());
    }

    private void notify(PlayerRef viewer, SecurityMessageKey key, Map<String, String> placeholders) {
        sink.deliver(viewer, messages.resolve(viewer, key, placeholders));
    }

    private Component render(PlayerRef viewer, SecurityMessageKey key) {
        return StyledText.render(messages.resolve(viewer, key, Map.of()));
    }
}
