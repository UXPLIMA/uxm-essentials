package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;

import com.uxplima.uxmlib.text.GlyphWidthTable;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramAim {

    static final double BLOCKS_PER_PIXEL = 1.0 / 40.0;

    static final int HEAD_PIXELS = 9;

    static final double MARGIN = 0.15;

    private static final double PARALLEL = 1.0e-9;

    private HologramAim() {}

    record Panel(double x, double z, double bottom, double height, double halfWidth) {}

    static OptionalDouble hit(
            double ex, double ey, double ez, double dx, double dy, double dz, Panel panel, double reach) {
        Objects.requireNonNull(panel, "panel");
        double nx = ex - panel.x();
        double nz = ez - panel.z();
        double flat = Math.hypot(nx, nz);
        if (flat < PARALLEL) {
            return OptionalDouble.empty();
        }
        return hitFacing(ex, ey, ez, dx, dy, dz, panel, nx / flat, nz / flat, reach);
    }

    static OptionalDouble hitFacing(
            double ex,
            double ey,
            double ez,
            double dx,
            double dy,
            double dz,
            Panel panel,
            double nx,
            double nz,
            double reach) {
        Objects.requireNonNull(panel, "panel");
        double towards = dx * nx + dz * nz;
        if (Math.abs(towards) < PARALLEL) {
            return OptionalDouble.empty();
        }
        double along = ((panel.x() - ex) * nx + (panel.z() - ez) * nz) / towards;
        if (along <= 0 || along > reach) {
            return OptionalDouble.empty();
        }
        double lateral = (ex + dx * along - panel.x()) * -nz + (ez + dz * along - panel.z()) * nx;
        double py = ey + dy * along;
        boolean across = Math.abs(lateral) <= panel.halfWidth() + MARGIN;
        boolean up = py >= panel.bottom() - MARGIN && py <= panel.bottom() + panel.height() + MARGIN;
        return across && up ? OptionalDouble.of(along) : OptionalDouble.empty();
    }

    static int widestLinePixels(Component text) {
        Objects.requireNonNull(text, "text");
        List<StringBuilder> lines = new ArrayList<>();
        List<int[]> heads = new ArrayList<>();
        lines.add(new StringBuilder());
        heads.add(new int[1]);
        walk(text, lines, heads);
        int widest = 0;
        for (int i = 0; i < lines.size(); i++) {
            widest = Math.max(widest, GlyphWidthTable.widthOf(lines.get(i), false) + heads.get(i)[0] * HEAD_PIXELS);
        }
        return widest;
    }

    static int lineCount(Component text) {
        Objects.requireNonNull(text, "text");
        List<StringBuilder> lines = new ArrayList<>();
        lines.add(new StringBuilder());
        walk(text, lines, new ArrayList<>(List.of(new int[1])));
        return lines.size();
    }

    private static void walk(Component node, List<StringBuilder> lines, List<int[]> heads) {
        if (node instanceof TextComponent text) {
            String content = text.content();
            for (int i = 0; i < content.length(); i++) {
                char c = content.charAt(i);
                if (c == '\n') {
                    lines.add(new StringBuilder());
                    heads.add(new int[1]);
                } else {
                    lines.get(lines.size() - 1).append(c);
                }
            }
        } else if (node instanceof ObjectComponent) {
            heads.get(heads.size() - 1)[0]++;
        }
        for (Component child : node.children()) {
            walk(child, lines, heads);
        }
    }
}
