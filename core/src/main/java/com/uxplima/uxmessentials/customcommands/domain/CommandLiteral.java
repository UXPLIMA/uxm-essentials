package com.uxplima.uxmessentials.customcommands.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record CommandLiteral(String name, List<String> aliases, Map<String, List<String>> localizedAliases) {

    public CommandLiteral {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(localizedAliases, "localizedAliases");
        if (!validWord(name)) {
            throw new IllegalArgumentException("command name must be a single word without a leading slash: " + name);
        }
        aliases = List.copyOf(aliases);
        Map<String, List<String>> snapshot = new LinkedHashMap<>();
        localizedAliases.forEach((locale, words) -> snapshot.put(locale, List.copyOf(words)));
        localizedAliases = Map.copyOf(snapshot);
    }

    public static CommandLiteral of(String name) {
        return new CommandLiteral(name, List.of(), Map.of());
    }

    public static boolean validWord(String candidate) {
        if (candidate == null || candidate.isBlank() || candidate.charAt(0) == '/') {
            return false;
        }
        return candidate.codePoints().noneMatch(Character::isWhitespace);
    }

    public CommandLiteral withAliases(List<String> replacement) {
        return new CommandLiteral(name, replacement, localizedAliases);
    }

    public CommandLiteral withLocalizedAliases(Map<String, List<String>> replacement) {
        return new CommandLiteral(name, aliases, replacement);
    }

    public List<String> allWords() {
        List<String> words = new java.util.ArrayList<>();
        words.add(name);
        words.addAll(aliases);
        localizedAliases.values().forEach(words::addAll);
        return List.copyOf(words);
    }
}
