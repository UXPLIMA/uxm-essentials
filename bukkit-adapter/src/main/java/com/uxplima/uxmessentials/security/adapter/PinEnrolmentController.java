package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.adapter.inbound.gui.KeypadActions;
import com.uxplima.uxmessentials.security.adapter.inbound.gui.PinKeypadView;
import com.uxplima.uxmessentials.security.application.PinSetResult;
import com.uxplima.uxmessentials.security.application.SetPin;
import com.uxplima.uxmessentials.security.domain.PinPolicy;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PinEnrolmentController implements KeypadActions {

    private final SetPin setPin;
    private final PinPolicy pinPolicy;
    private final PinEnrolmentSessions sessions;
    private final VerificationSessions freezes;
    private final PinKeypadView keypad;
    private final VerificationFeedback feedback;
    private final FreezeGameMode gameMode;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink sink;
    private final Consumer<PlayerRef> verifyInstead;

    public PinEnrolmentController(
            SetPin setPin,
            PinPolicy pinPolicy,
            PinEnrolmentSessions sessions,
            VerificationSessions freezes,
            PinKeypadView keypad,
            VerificationFeedback feedback,
            FreezeGameMode gameMode,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink,
            Consumer<PlayerRef> verifyInstead) {
        this.setPin = Objects.requireNonNull(setPin, "setPin");
        this.pinPolicy = Objects.requireNonNull(pinPolicy, "pinPolicy");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.freezes = Objects.requireNonNull(freezes, "freezes");
        this.keypad = Objects.requireNonNull(keypad, "keypad");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.gameMode = Objects.requireNonNull(gameMode, "gameMode");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.verifyInstead = Objects.requireNonNull(verifyInstead, "verifyInstead");
    }

    public void abandon(UUID playerId) {
        sessions.clear(Objects.requireNonNull(playerId, "playerId"));
    }

    public void begin(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        sessions.begin(viewer.uuid());
        gameMode.apply(player);
        notify(viewer, SecurityMessageKey.SECURITY_PIN_CREATE_PROMPT);
        keypad.openCreate(player, viewer);
        feedback.prompt(viewer);
    }

    @Override
    public void submit(Player player, PlayerRef viewer, String candidate) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(candidate, "candidate");
        if (!sessions.isPending(viewer.uuid())) {
            return;
        }
        sessions.firstEntry(viewer.uuid())
                .ifPresentOrElse(
                        first -> confirmAgainst(player, viewer, first, candidate),
                        () -> takeFirst(player, viewer, candidate));
    }

    @Override
    public void requestTotp(Player player, PlayerRef viewer) {}

    private void takeFirst(Player player, PlayerRef viewer, String candidate) {
        MessageKey refusal = refusalFor(candidate);
        if (refusal != null) {
            notifyRefusal(viewer, refusal);
            restart(player, viewer);
            return;
        }
        sessions.rememberFirst(viewer.uuid(), candidate);
        notify(viewer, SecurityMessageKey.SECURITY_PIN_CREATE_CONFIRM);
        keypad.ensureCreateOpen(player, viewer, true);
    }

    private void confirmAgainst(Player player, PlayerRef viewer, String first, String candidate) {
        if (!first.equals(candidate)) {
            notify(viewer, SecurityMessageKey.SECURITY_PIN_CREATE_MISMATCH);
            feedback.failure(viewer, 0);
            restart(player, viewer);
            return;
        }
        OptionalLong token = sessions.token(viewer.uuid());
        if (token.isEmpty()) {
            return;
        }
        scheduler.async(() -> {
            PinSetResult result = setPin.set(viewer.uuid(), candidate);
            scheduler.onEntity(viewer, () -> applyResult(player, viewer, result, token.getAsLong()));
        });
    }

    private void applyResult(Player player, PlayerRef viewer, PinSetResult result, long token) {
        if (!sessions.isPending(viewer.uuid(), token)) {
            return;
        }
        if (result == PinSetResult.ALREADY_SET) {
            sessions.clear(viewer.uuid());
            verifyInstead.accept(viewer);
            return;
        }
        if (result != PinSetResult.SET) {
            notifyRefusal(viewer, refusalKey(result));
            restart(player, viewer);
            return;
        }
        sessions.clear(viewer.uuid());
        freezes.clear(viewer.uuid());
        keypad.closeFor(viewer);
        gameMode.restore(player);
        notify(viewer, SecurityMessageKey.SECURITY_PIN_CREATE_DONE);
        feedback.success(viewer);
    }

    private void restart(Player player, PlayerRef viewer) {
        sessions.restart(viewer.uuid());
        keypad.ensureCreateOpen(player, viewer, false);
    }

    private @org.jspecify.annotations.Nullable MessageKey refusalFor(String candidate) {
        PinSetResult dryRun = setPin.validate(candidate);
        return dryRun == PinSetResult.SET ? null : refusalKey(dryRun);
    }

    private static MessageKey refusalKey(PinSetResult result) {
        return switch (result) {
            case TOO_SHORT -> SecurityMessageKey.SECURITY_PIN_TOO_SHORT;
            case TOO_LONG -> SecurityMessageKey.SECURITY_PIN_TOO_LONG;
            case NOT_NUMERIC -> SecurityMessageKey.SECURITY_PIN_NOT_NUMERIC;
            case BLOCKED -> SecurityMessageKey.SECURITY_PIN_BLOCKED;
            case SET, ALREADY_SET -> SecurityMessageKey.SECURITY_PIN_CREATE_DONE;
        };
    }

    private void notify(PlayerRef viewer, MessageKey key) {
        sink.deliver(viewer, messages.resolve(viewer, key, Map.of()));
    }

    private void notifyRefusal(PlayerRef viewer, MessageKey key) {
        Map<String, String> placeholders;
        if (key == SecurityMessageKey.SECURITY_PIN_TOO_SHORT) {
            placeholders = Map.of("min", Integer.toString(pinPolicy.minLength()));
        } else if (key == SecurityMessageKey.SECURITY_PIN_TOO_LONG) {
            placeholders = Map.of("max", Integer.toString(pinPolicy.maxLength()));
        } else {
            placeholders = Map.of();
        }
        sink.deliver(viewer, messages.resolve(viewer, key, placeholders));
    }
}
