package com.uxplima.uxmessentials.commandcontrol.application;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.shared.application.command.CommandLocales;

public final class LanguageWords {

    private final Map<String, Set<String>> tagsByWord;
    private final Set<String> hidden;

    private LanguageWords(Map<String, Set<String>> tagsByWord, Set<String> hidden) {
        this.tagsByWord = tagsByWord;
        this.hidden = hidden;
    }

    public static LanguageWords of(Map<String, List<String>> wordsByTag) {
        return of(wordsByTag, List.of());
    }

    public static LanguageWords of(Map<String, List<String>> wordsByTag, List<String> hiddenWords) {
        Objects.requireNonNull(wordsByTag, "wordsByTag");
        Objects.requireNonNull(hiddenWords, "hiddenWords");
        Set<String> hidden = new HashSet<>();
        for (String word : hiddenWords) {
            if (word != null && !word.isBlank()) {
                hidden.add(word(word));
            }
        }
        Map<String, Set<String>> tags = new HashMap<>();
        wordsByTag.forEach((tag, words) -> CommandLocales.normalize(tag).ifPresent(normalized -> {
            for (String word : words) {
                if (word != null && !word.isBlank()) {
                    tags.computeIfAbsent(word(word), ignored -> new HashSet<>()).add(normalized);
                }
            }
        }));
        Map<String, Set<String>> frozen = new HashMap<>();
        tags.forEach((word, held) -> frozen.put(word, Set.copyOf(held)));
        return new LanguageWords(Map.copyOf(frozen), Set.copyOf(hidden));
    }

    public boolean isEmpty() {
        return tagsByWord.isEmpty() && hidden.isEmpty();
    }

    public boolean hiddenFor(String label, Locale reader) {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(reader, "reader");
        String word = word(label);
        int colon = word.indexOf(':');
        String bare = colon < 0 ? word : word.substring(colon + 1);
        if (hidden.contains(bare)) {
            return true;
        }
        Set<String> tags = tagsByWord.get(bare);
        return tags != null && tags.stream().noneMatch(tag -> CommandLocales.matches(tag, reader));
    }

    private static String word(String raw) {
        String trimmed = raw.strip().toLowerCase(Locale.ROOT);
        return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
    }
}
