package com.uxplima.uxmessentials.shared.application.placeholder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class PlaceholderCatalog {

    private static final String OTHER_PLAYER = "p_";

    private static final List<PlaceholderSpec> ALL = Stream.of(
                    SharedPlaceholderKeys.all(),
                    DestinationPlaceholderKeys.all(),
                    EconomyPlaceholderKeys.all(),
                    SocialPlaceholderKeys.all(),
                    StatePlaceholderKeys.all(),
                    ContentPlaceholderKeys.all(),
                    WorldMechanicsPlaceholderKeys.all())
            .flatMap(List::stream)
            .toList();

    private PlaceholderCatalog() {}

    public static List<PlaceholderSpec> all() {
        return ALL;
    }

    public static List<String> areas() {
        List<String> areas = new ArrayList<>(
                ALL.stream().map(PlaceholderSpec::area).distinct().sorted().toList());
        if (areas.remove("shared")) {
            areas.addFirst("shared");
        }
        return List.copyOf(areas);
    }

    public static List<PlaceholderSpec> forArea(String area) {
        Objects.requireNonNull(area, "area");
        String wanted = area.toLowerCase(Locale.ROOT);
        return ALL.stream()
                .filter(spec -> spec.area().equals(wanted))
                .sorted(Comparator.comparing(PlaceholderSpec::key))
                .toList();
    }

    public static Optional<PlaceholderSpec> find(String key) {
        Objects.requireNonNull(key, "key");
        String wanted = key.toLowerCase(Locale.ROOT);
        Optional<PlaceholderSpec> exact = ALL.stream()
                .filter(spec ->
                        spec.shape() == PlaceholderShape.FIXED && spec.key().equals(wanted))
                .findFirst();
        if (exact.isPresent()) {
            return exact;
        }
        return ALL.stream()
                .filter(spec -> spec.shape() == PlaceholderShape.FAMILY && spec.covers(wanted))
                .max(Comparator.comparingInt(spec -> spec.head().length()));
    }

    public static boolean markup(String key) {
        Objects.requireNonNull(key, "key");
        String wanted = key.toLowerCase(Locale.ROOT);
        if (wanted.startsWith(OTHER_PLAYER)) {
            String tail = wanted.substring(OTHER_PLAYER.length());
            for (int split = tail.indexOf('_'); split > 0; split = tail.indexOf('_', split + 1)) {
                Optional<PlaceholderSpec> read = find(tail.substring(split + 1));
                if (read.isPresent()) {
                    return read.get().markup();
                }
            }
            return false;
        }
        return find(wanted).map(PlaceholderSpec::markup).orElse(false);
    }
}
