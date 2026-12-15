package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramTokens {

    private static final String PLAYER = "{player}";
    private static final String PAGE = "{page}";
    private static final String PAGES = "{pages}";

    private HologramTokens() {}

    static boolean hasToken(String source) {
        return source.contains(PLAYER) || source.contains(PAGE) || source.contains(PAGES);
    }

    static String resolve(String source, String player, int page, int pages) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(player, "player");
        return source.replace(PLAYER, player)
                .replace(PAGES, Integer.toString(pages))
                .replace(PAGE, Integer.toString(page));
    }
}
