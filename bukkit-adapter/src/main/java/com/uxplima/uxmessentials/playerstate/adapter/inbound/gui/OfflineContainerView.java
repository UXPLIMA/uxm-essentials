package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OfflineContainerView {

    private final MirrorEditing editing;

    public OfflineContainerView(MirrorEditing editing) {
        this.editing = Objects.requireNonNull(editing, "editing");
    }

    public void openInventory(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        editing.edits().openOffline(viewer, subject, MirrorKind.INVENTORY, InvseeView.mayModify(viewer), shown);
    }

    public void openEnderChest(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        editing.edits().openOffline(viewer, subject, MirrorKind.ENDER, true, shown);
    }
}
