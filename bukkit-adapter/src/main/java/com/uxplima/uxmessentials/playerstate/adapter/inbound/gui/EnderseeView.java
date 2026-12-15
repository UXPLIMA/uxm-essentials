package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EnderseeView {

    private final MirrorEditing editing;

    public EnderseeView(MirrorEditing editing) {
        this.editing = Objects.requireNonNull(editing, "editing");
    }

    public void open(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        editing.edits().openOnline(viewer, subject, MirrorKind.ENDER, true, shown);
    }
}
