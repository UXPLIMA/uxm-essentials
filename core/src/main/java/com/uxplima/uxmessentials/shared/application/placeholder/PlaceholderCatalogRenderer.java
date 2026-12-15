package com.uxplima.uxmessentials.shared.application.placeholder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class PlaceholderCatalogRenderer {

    public static final int PAGE_SIZE = 8;

    private PlaceholderCatalogRenderer() {}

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
        for (String area : PlaceholderCatalog.areas()) {
            int count = PlaceholderCatalog.forArea(area).size();
            lines.add(area + ": " + count + (count == 1 ? " key" : " keys"));
        }
        return List.copyOf(lines);
    }

    public static Page page(String area, int requested) {
        Objects.requireNonNull(area, "area");
        List<PlaceholderSpec> entries = PlaceholderCatalog.forArea(area.toLowerCase(Locale.ROOT));
        if (entries.isEmpty()) {
            return new Page(area, 1, 1, List.of());
        }
        int pages = (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int number = Math.clamp(requested, 1, pages);
        int from = (number - 1) * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, entries.size());
        List<String> lines = new ArrayList<>();
        for (PlaceholderSpec spec : entries.subList(from, to)) {
            lines.add(line(spec));
        }
        return new Page(area, number, pages, lines);
    }

    public static String line(PlaceholderSpec spec) {
        Objects.requireNonNull(spec, "spec");
        return spec.placeholder() + " [" + spec.scope().name().toLowerCase(Locale.ROOT) + "] " + spec.description();
    }

    public static String markdown() {
        StringBuilder out = new StringBuilder("# uxmEssentials placeholders\n");
        for (String area : PlaceholderCatalog.areas()) {
            out.append("\n## ").append(area).append("\n\n");
            out.append("| Placeholder | Reads | What it renders |\n");
            out.append("|-------------|-------|-----------------|\n");
            for (PlaceholderSpec spec : PlaceholderCatalog.forArea(area)) {
                out.append("| `")
                        .append(spec.placeholder())
                        .append("` | ")
                        .append(spec.scope().name().toLowerCase(Locale.ROOT))
                        .append(" | ")
                        .append(spec.description().replace("|", "\\|"))
                        .append(" |\n");
            }
        }
        return out.toString();
    }

    public static Optional<String> suggest(String typed) {
        Objects.requireNonNull(typed, "typed");
        String wanted = typed.toLowerCase(Locale.ROOT);
        return PlaceholderCatalog.areas().stream()
                .filter(area -> area.startsWith(wanted) || wanted.startsWith(area))
                .findFirst();
    }
}
