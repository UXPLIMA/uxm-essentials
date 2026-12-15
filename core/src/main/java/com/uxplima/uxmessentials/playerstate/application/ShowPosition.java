package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerInfo;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class ShowPosition {

    private final PlayerInfo info;
    private final Notifier notifier;

    public ShowPosition(PlayerInfo info, Notifier notifier) {
        this.info = Objects.requireNonNull(info, "info");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef who) {
        showFor(who, who);
    }

    public void showFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        Optional<Position> position = info.positionOf(subject);
        if (position.isEmpty()) {
            return;
        }
        Position at = position.get();
        Map<String, String> data = Map.of(
                "world", at.world().name(),
                "x", Integer.toString(at.blockX()),
                "y", Integer.toString(at.blockY()),
                "z", Integer.toString(at.blockZ()),
                "yaw", Long.toString(Math.round(at.yaw())),
                "pitch", Long.toString(Math.round(at.pitch())),
                "player", subject.name());
        notifier.send(
                actor,
                actor.equals(subject) ? PlayerstateMessageKey.GETPOS_SHOW : PlayerstateMessageKey.GETPOS_SHOW_OTHER,
                data);
    }
}
