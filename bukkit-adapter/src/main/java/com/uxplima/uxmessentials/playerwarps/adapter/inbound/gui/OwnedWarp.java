package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record OwnedWarp(PlayerRef owner, PlayerWarp warp) {

    public OwnedWarp {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(warp, "warp");
    }
}
