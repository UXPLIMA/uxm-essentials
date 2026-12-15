package com.uxplima.uxmessentials.shared.application.permission;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class PermissionCatalogRenderer {

    public static final int PAGE_SIZE = 8;

    private PermissionCatalogRenderer() {}

    public record Page(String area, int number, int of, List<String> lines) {

        public Page {
            Objects.requireNonNull(area, "area");
            lines = List.copyOf(lines);
        }

        public boolean empty() {
            return lines.isEmpty();
        }
    }

    public static List<String> areas() {
        List<String> lines = new ArrayList<>();
        for (String area : PermissionCatalog.areas()) {
            int count = PermissionCatalog.forArea(area).size();
            lines.add(area + ": " + count + (count == 1 ? " node" : " nodes"));
        }
        return List.copyOf(lines);
    }

    public static Page page(String area, int requested) {
        Objects.requireNonNull(area, "area");
        List<PermissionSpec> entries = PermissionCatalog.forArea(area.toLowerCase(Locale.ROOT));
        if (entries.isEmpty()) {
            return new Page(area, 1, 1, List.of());
        }
        int pages = (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int number = Math.clamp(requested, 1, pages);
        int from = (number - 1) * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, entries.size());
        List<String> lines = new ArrayList<>();
        for (PermissionSpec spec : entries.subList(from, to)) {
            lines.add(line(spec));
        }
        return new Page(area, number, pages, lines);
    }

    public static String line(PermissionSpec spec) {
        Objects.requireNonNull(spec, "spec");
        return spec.node() + " [" + fallback(spec) + "] " + spec.description();
    }

    public static String markdown() {
        StringBuilder out = new StringBuilder("# uxmEssentials permissions\n");
        for (String area : PermissionCatalog.areas()) {
            out.append("\n## ").append(area).append("\n\n");
            out.append("| Node | Default | What it grants |\n");
            out.append("|------|---------|----------------|\n");
            for (PermissionSpec spec : PermissionCatalog.forArea(area)) {
                out.append("| `")
                        .append(spec.node())
                        .append("` | `")
                        .append(fallback(spec))
                        .append("` | ")
                        .append(spec.description().replace("|", "\\|"))
                        .append(" |\n");
            }
        }
        return out.toString();
    }

    private static String fallback(PermissionSpec spec) {
        if (!spec.registrable()) {
            return spec.shape().name().toLowerCase(Locale.ROOT);
        }
        return spec.fallback().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public static Optional<String> suggest(String typed) {
        Objects.requireNonNull(typed, "typed");
        String wanted = typed.toLowerCase(Locale.ROOT);
        return PermissionCatalog.areas().stream()
                .filter(area -> area.startsWith(wanted) || wanted.startsWith(area))
                .findFirst();
    }
}
