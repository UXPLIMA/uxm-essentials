package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvseeView {

    private final MirrorEditing editing;

    public InvseeView(MirrorEditing editing) {
        this.editing = Objects.requireNonNull(editing, "editing");
    }

    public void open(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        editing.edits().openOnline(viewer, subject, MirrorKind.INVENTORY, mayModify(viewer), shown);
    }

    static boolean mayModify(PlayerRef viewer) {
        return LivePlayers.of(viewer)
                .map(player -> player.hasPermission(PlayerstatePermissions.INVSEE_MODIFY))
                .orElse(false);
    }
}
