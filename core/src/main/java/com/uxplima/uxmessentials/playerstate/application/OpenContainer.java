package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.InventoryViewer;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class OpenContainer {

    private final InventoryViewer viewer;
    private final Notifier notifier;

    public OpenContainer(InventoryViewer viewer, Notifier notifier) {
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void openInventory(PlayerRef looker, PlayerRef subject) {
        Objects.requireNonNull(looker, "looker");
        Objects.requireNonNull(subject, "subject");
        viewer.viewInventory(
                looker,
                subject,
                () -> notifier.send(looker, PlayerstateMessageKey.INVSEE_OPENED, Map.of("player", subject.name())));
    }

    public void openEnderChest(PlayerRef looker, PlayerRef subject) {
        Objects.requireNonNull(looker, "looker");
        Objects.requireNonNull(subject, "subject");
        viewer.viewEnderChest(
                looker,
                subject,
                () -> notifier.send(looker, PlayerstateMessageKey.ENDERSEE_OPENED, Map.of("player", subject.name())));
    }
}
