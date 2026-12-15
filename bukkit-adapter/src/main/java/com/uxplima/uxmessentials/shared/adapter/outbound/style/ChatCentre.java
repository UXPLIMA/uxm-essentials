package com.uxplima.uxmessentials.shared.adapter.outbound.style;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChatCentre {

    private static final List<String> MARKERS = List.of("<center>", "<centre>");

    private ChatCentre() {}

    public static Optional<String> afterMarker(String line) {
        Objects.requireNonNull(line, "line");
        String trimmed = line.stripLeading();
        for (String marker : MARKERS) {
            if (trimmed.regionMatches(true, 0, marker, 0, marker.length())) {
                return Optional.of(trimmed.substring(marker.length()));
            }
        }
        return Optional.empty();
    }
}
