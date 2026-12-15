package com.uxplima.uxmessentials.shared.adapter.outbound.board;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.board.BoardAnswers;
import org.jspecify.annotations.Nullable;

public final class BoardHeads {

    public static final String PREFIX = "uxm_essentials_";

    private static final String OWN = "head";
    private static final String TOP = "top_";
    private static final String HEAD_FIELD = "_head";

    private final AtomicReference<@Nullable BoardAnswers> answers = new AtomicReference<>();

    void answerFrom(BoardAnswers built) {
        answers.set(Objects.requireNonNull(built, "built"));
    }

    public @Nullable Component head(@Nullable UUID reader, @Nullable String readerName, String request) {
        Objects.requireNonNull(request, "request");
        BoardAnswers current = answers.get();
        return current == null ? null : current.headComponent(reader, readerName, request);
    }

    public TagResolver tags(@Nullable UUID reader, @Nullable String readerName) {
        return new HeadTags(this, reader, readerName);
    }

    public static boolean mentions(String source) {
        return holds(source, "<" + PREFIX);
    }

    public static boolean mentionsReader(String source) {
        return holds(source, "<" + PREFIX + OWN + ">");
    }

    private static boolean holds(String source, String wanted) {
        for (int at = source.indexOf('<'); at >= 0; at = source.indexOf('<', at + 1)) {
            if (source.regionMatches(true, at, wanted, 0, wanted.length())) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable String requestOf(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.startsWith(PREFIX)) {
            return null;
        }
        String request = lower.substring(PREFIX.length());
        boolean head = request.equals(OWN) || (request.startsWith(TOP) && request.endsWith(HEAD_FIELD));
        return head ? request : null;
    }

    private record HeadTags(
            BoardHeads heads,
            @Nullable UUID reader,
            @Nullable String readerName) implements TagResolver {

        @Override
        public @Nullable Tag resolve(String name, ArgumentQueue arguments, Context ctx) {
            String request = requestOf(name);
            if (request == null) {
                return null;
            }
            Component head = heads.head(reader, readerName, request);
            return head == null ? null : Tag.selfClosingInserting(head);
        }

        @Override
        public boolean has(String name) {
            return requestOf(name) != null;
        }
    }
}
