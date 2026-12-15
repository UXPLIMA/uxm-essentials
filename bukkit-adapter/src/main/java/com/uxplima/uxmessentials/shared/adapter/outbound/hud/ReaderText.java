package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReaderText {

    public static final String PREFIX_TOKEN = "{prefix}";

    public static final String SUFFIX_TOKEN = "{suffix}";

    private static final String RELATIONAL = "%rel_";

    public record Affix(String prefix, String suffix) {

        public static final Affix NONE = new Affix("", "");

        public Affix {
            Objects.requireNonNull(prefix, "prefix");
            Objects.requireNonNull(suffix, "suffix");
        }
    }

    private final Predicate<String> isLine;
    private final BiFunction<UUID, String, String> lines;
    private final Function<UUID, Affix> affixes;
    private final BiFunction<UUID, UUID, UnaryOperator<String>> relational;

    public ReaderText(
            Predicate<String> isLine,
            BiFunction<UUID, String, String> lines,
            Function<UUID, Affix> affixes,
            BiFunction<UUID, UUID, UnaryOperator<String>> relational) {
        this.isLine = Objects.requireNonNull(isLine, "isLine");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.affixes = Objects.requireNonNull(affixes, "affixes");
        this.relational = Objects.requireNonNull(relational, "relational");
    }

    public static ReaderText forServer(Function<UUID, Affix> affixes) {
        return new ReaderText(
                HudText::isCatalogLine, HudText::lineFor, affixes, PlaceholderApiSupport::relationalMarkupBridge);
    }

    public boolean dependsOnReader(UUID target, String source) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(source, "source");
        if (isLine.test(source) || source.contains(RELATIONAL)) {
            return true;
        }
        Affix affix = affixes.apply(target);
        return (source.contains(PREFIX_TOKEN) && isLine.test(affix.prefix()))
                || (source.contains(SUFFIX_TOKEN) && isLine.test(affix.suffix()));
    }

    public String forReader(UUID target, String source, UUID reader) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(reader, "reader");
        String line = lines.apply(reader, source);
        if (line.contains(PREFIX_TOKEN) || line.contains(SUFFIX_TOKEN)) {
            Affix affix = affixes.apply(target);
            line = line.replace(PREFIX_TOKEN, lines.apply(reader, affix.prefix()))
                    .replace(SUFFIX_TOKEN, lines.apply(reader, affix.suffix()));
        }
        UUID relationalReader = PlayerRef.SYSTEM_UUID.equals(reader) ? target : reader;
        return relational.apply(relationalReader, target).apply(line);
    }
}
