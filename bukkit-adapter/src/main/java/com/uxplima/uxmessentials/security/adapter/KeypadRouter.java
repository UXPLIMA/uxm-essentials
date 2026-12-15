package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.security.adapter.inbound.gui.KeypadActions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KeypadRouter implements KeypadActions {

    private final ReauthSessions reauthSessions;
    private final PinEnrolmentSessions enrolmentSessions;
    private final VerificationSessions freezes;
    private final KeypadActions joinActions;
    private final KeypadActions reauthActions;
    private final KeypadActions enrolmentActions;

    public KeypadRouter(
            ReauthSessions reauthSessions,
            PinEnrolmentSessions enrolmentSessions,
            VerificationSessions freezes,
            KeypadActions joinActions,
            KeypadActions reauthActions,
            KeypadActions enrolmentActions) {
        this.reauthSessions = Objects.requireNonNull(reauthSessions, "reauthSessions");
        this.enrolmentSessions = Objects.requireNonNull(enrolmentSessions, "enrolmentSessions");
        this.freezes = Objects.requireNonNull(freezes, "freezes");
        this.joinActions = Objects.requireNonNull(joinActions, "joinActions");
        this.reauthActions = Objects.requireNonNull(reauthActions, "reauthActions");
        this.enrolmentActions = Objects.requireNonNull(enrolmentActions, "enrolmentActions");
    }

    @Override
    public void submit(Player player, PlayerRef viewer, String candidate) {
        actionsFor(viewer).submit(player, viewer, candidate);
    }

    @Override
    public void requestTotp(Player player, PlayerRef viewer) {
        actionsFor(viewer).requestTotp(player, viewer);
    }

    private KeypadActions actionsFor(PlayerRef viewer) {
        if (enrolmentSessions.isPending(viewer.uuid()) && freezes.isPending(viewer.uuid())) {
            return enrolmentActions;
        }
        if (freezes.isPending(viewer.uuid())) {
            return joinActions;
        }
        return reauthSessions.isPending(viewer.uuid()) ? reauthActions : joinActions;
    }
}
