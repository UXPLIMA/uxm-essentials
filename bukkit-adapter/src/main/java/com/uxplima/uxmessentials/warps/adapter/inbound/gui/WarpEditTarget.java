package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record WarpEditTarget(String warpName, @Nullable PlayerRef owner, WarpDisplay display) {

    public WarpEditTarget {
        Objects.requireNonNull(warpName, "warpName");
        Objects.requireNonNull(display, "display");
    }
}
