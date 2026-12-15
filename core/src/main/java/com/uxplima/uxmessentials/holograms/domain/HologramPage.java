package com.uxplima.uxmessentials.holograms.domain;

import java.util.List;
import java.util.Objects;

public record HologramPage(List<HologramLine> lines) {

    public HologramPage {
        Objects.requireNonNull(lines, "lines");
        lines = List.copyOf(lines);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("a hologram page needs at least one line");
        }
    }

    public static HologramPage of(List<HologramLine> lines) {
        return new HologramPage(lines);
    }

    public int lineCount() {
        return lines.size();
    }
}
