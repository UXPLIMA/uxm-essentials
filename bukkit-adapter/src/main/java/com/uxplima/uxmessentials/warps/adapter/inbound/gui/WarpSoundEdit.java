package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.warps.domain.WarpName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record WarpSoundEdit(WarpName warp, boolean departure) {

    public WarpSoundEdit {
        Objects.requireNonNull(warp, "warp");
    }
}
