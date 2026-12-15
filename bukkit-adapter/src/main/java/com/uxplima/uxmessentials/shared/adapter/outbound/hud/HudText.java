package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardHeads;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyleTags;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.message.CatalogLines;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HudText {

    private static volatile CatalogLines catalogLines = CatalogLines.none();

    private static volatile Function<UUID, Locale> languages = viewer -> Locale.ROOT;

    private static final int PARSED_LIMIT = 4096;

    private static volatile Parsed parsed = new Parsed(StyleTags.theme(), new ConcurrentHashMap<>());

    private static volatile BoardHeads heads = new BoardHeads();

    private HudText() {}

    public static void useLanguages(Function<UUID, Locale> resolver) {
        languages = Objects.requireNonNull(resolver, "resolver");
    }

    public static Locale languageOf(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return languages.apply(viewer);
    }

    public static void useBoardHeads(BoardHeads boardHeads) {
        heads = Objects.requireNonNull(boardHeads, "boardHeads");
    }

    public static void useCatalogLines(CatalogLines lines) {
        catalogLines = Objects.requireNonNull(lines, "lines");
    }

    public static boolean isCatalogLine(String source) {
        return catalogLines.isCatalogLine(source);
    }

    public static String lineForEverybody(String source) {
        return lineFor(PlayerRef.SYSTEM_UUID, source);
    }

    public static String lineFor(UUID viewer, String source) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(source, "source");
        return catalogLines.expand(new PlayerRef(viewer, ""), source);
    }

    public static Component render(UUID viewer, String miniMessageSource) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(miniMessageSource, "miniMessageSource");
        String expanded = PlaceholderApiSupport.markupBridge(viewer).apply(lineFor(viewer, miniMessageSource));
        return parse(viewer, expanded);
    }

    public static Component parse(UUID viewer, String miniMessageSource) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(miniMessageSource, "miniMessageSource");
        if (BoardHeads.mentions(miniMessageSource)) {
            return StyledText.render(miniMessageSource, heads.tags(viewer, null));
        }
        return parse(miniMessageSource);
    }

    public static Component parse(String miniMessageSource) {
        Objects.requireNonNull(miniMessageSource, "miniMessageSource");
        if (BoardHeads.mentions(miniMessageSource)) {
            return StyledText.render(miniMessageSource, heads.tags(null, null));
        }
        Theme theme = StyleTags.theme();
        Parsed held = parsed;
        if (held.theme() != theme) {
            held = new Parsed(theme, new ConcurrentHashMap<>());
            parsed = held;
        }
        @Nullable Component line = held.lines().get(miniMessageSource);
        if (line == null) {
            line = StyledText.render(miniMessageSource);
            if (held.lines().size() >= PARSED_LIMIT) {
                held.lines().clear();
            }
            held.lines().put(miniMessageSource, line);
        }
        return line;
    }

    private record Parsed(Theme theme, Map<String, Component> lines) {}
}
