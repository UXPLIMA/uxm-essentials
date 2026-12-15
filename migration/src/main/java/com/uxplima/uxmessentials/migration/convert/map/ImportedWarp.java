package com.uxplima.uxmessentials.migration.convert.map;

import java.util.Objects;

import com.uxplima.uxmessentials.warps.domain.Warp;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedWarp(Warp warp) {

    public ImportedWarp {
        Objects.requireNonNull(warp, "warp");
    }
}
