package com.uxplima.uxmessentials.security.adapter;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.adapter.inbound.gui.KeypadActions;
import com.uxplima.uxmessentials.security.adapter.inbound.gui.PinKeypadView;
import com.uxplima.uxmessentials.security.application.AttemptLimiter;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReauthController implements KeypadActions {

    private final TwoFactorRepository repository;
    private final ProofChecks checks;
    private final AttemptLimiter limiter;
    private final ReauthState reauthState;
    private final ReauthSessions sessions;
    private final PinKeypadView keypad;
    private final TotpPrompt totpPrompt;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final Clock clock;

    public ReauthController(
            TwoFactorRepository repository,
            ProofChecks checks,
            AttemptLimiter limiter,
            ReauthState reauthState,
            ReauthSessions sessions,
            PinKeypadView keypad,
            TotpPrompt totpPrompt,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.checks = Objects.requireNonNull(checks, "checks");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.reauthState = Objects.requireNonNull(reauthState, "reauthState");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.keypad = Objects.requireNonNull(keypad, "keypad");
        this.totpPrompt = Objects.requireNonNull(totpPrompt, "totpPrompt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void require(Player player, String commandLine) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(commandLine, "commandLine");
        PlayerRef ref = BukkitRefs.toRef(player);
        scheduler.async(() -> resolveRequirement(ref, commandLine));
    }

    public void onQuit(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        sessions.clear(viewer.uuid());
        reauthState.clear(viewer.uuid());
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

    private void resolveRequirement(PlayerRef ref, String commandLine) {
        if (limiter.isLockedOut(ref.uuid(), clock.instant())) {
            scheduler.onEntity(ref, () -> notify(ref, SecurityMessageKey.SECURITY_REAUTH_LOCKED_OUT));
            return;
        }
        TwoFactorRegistration registration = repository.find(ref.uuid()).orElse(null);
        if (registration == null || !registration.hasAnyFactor()) {
            allow(ref, commandLine);
            return;
        }
        sessions.begin(ref.uuid(), commandLine);
        boolean totpEnabled = registration.totpEnabled();
        scheduler.onEntity(ref, () -> promptReauth(ref, totpEnabled));
    }

    private void promptReauth(PlayerRef ref, boolean totpEnabled) {
        Player live = Bukkit.getPlayer(ref.uuid());
        if (live == null || !live.isOnline()) {
            sessions.clear(ref.uuid());
            return;
        }
        notify(ref, SecurityMessageKey.SECURITY_REAUTH_REQUIRED);
        keypad.open(live, ref, totpEnabled);
    }

    private void verifySubmission(Player player, PlayerRef viewer, String candidate, boolean reopenOnFailure) {
        OptionalLong token = sessions.token(viewer.uuid());
        if (token.isEmpty()) {
            return;
        }
        scheduler.async(() -> {
            ProofChecks.Checked checked = checks.check(viewer.uuid(), candidate);
            scheduler.onEntity(viewer, () -> applyResult(player, viewer, checked, token.getAsLong(), reopenOnFailure));
        });
    }

    private void applyResult(
            Player player, PlayerRef viewer, ProofChecks.Checked checked, long token, boolean reopenOnFailure) {
        if (!sessions.isPending(viewer.uuid(), token)) {
            return;
        }
        if (checked.status() == ProofChecks.Status.LOCKED_NOW
                || checked.status() == ProofChecks.Status.ALREADY_LOCKED
                || limiter.knownLockedOut(viewer.uuid(), clock.instant())) {
            fail(player, viewer, new AttemptLimiter.Outcome(true, 0), reopenOnFailure);
            return;
        }
        switch (checked.status()) {
            case PASSED -> succeed(viewer);
            case WRONG -> fail(player, viewer, new AttemptLimiter.Outcome(false, checked.remaining()), reopenOnFailure);
            case UNAVAILABLE -> {
                notify(viewer, SecurityMessageKey.SECURITY_VERIFY_UNAVAILABLE);
                askAgain(player, viewer, reopenOnFailure);
            }
            case BUSY -> askAgain(player, viewer, reopenOnFailure);
            case LOCKED_NOW, ALREADY_LOCKED -> {}
        }
    }

    private void succeed(PlayerRef viewer) {
        String commandLine = sessions.pendingCommand(viewer.uuid());
        sessions.clear(viewer.uuid());
        reauthState.stamp(viewer.uuid(), clock.instant());
        keypad.closeFor(viewer);
        notify(viewer, SecurityMessageKey.SECURITY_REAUTH_SUCCESS);
        if (commandLine != null) {
            redispatch(viewer, commandLine);
        }
    }

    private void fail(Player player, PlayerRef viewer, AttemptLimiter.Outcome outcome, boolean reopenOnFailure) {
        if (outcome.lockedOut()) {
            sessions.clear(viewer.uuid());
            keypad.closeFor(viewer);
            notify(viewer, SecurityMessageKey.SECURITY_REAUTH_LOCKED_OUT);
            return;
        }
        notify(viewer, SecurityMessageKey.SECURITY_REAUTH_FAILED);
        if (reopenOnFailure) {
            reopenKeypad(player, viewer);
        } else {
            keypad.retry(player, viewer);
        }
    }

    private void allow(PlayerRef ref, String commandLine) {
        reauthState.stamp(ref.uuid(), clock.instant());
        scheduler.onEntity(ref, () -> redispatch(ref, commandLine));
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

    private void redispatch(PlayerRef viewer, String commandLine) {
        Player live = Bukkit.getPlayer(viewer.uuid());
        if (live == null || !live.isOnline()) {
            return;
        }
        String body = commandLine.startsWith("/") ? commandLine.substring(1) : commandLine;
        if (!body.isBlank()) {
            live.performCommand(body);
        }
    }

    private void notify(PlayerRef viewer, SecurityMessageKey key) {
        sink.deliver(viewer, messages.resolve(viewer, key, Map.of()));
    }
}
