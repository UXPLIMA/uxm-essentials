package com.uxplima.uxmessentials.customcommands.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class CustomCommandCatalog {

    private CustomCommandCatalog() {}

    public static Loaded of(List<CustomCommand> commands) {
        Objects.requireNonNull(commands, "commands");
        List<CustomCommand> accepted = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Set<String> claimedWords = new HashSet<>();
        Set<String> claimedIds = new HashSet<>();
        for (CustomCommand command : commands) {
            if (!claimedIds.add(command.id().value())) {
                warnings.add("dropping a second definition of '" + command.id() + "'");
                continue;
            }
            String nameKey = key(command.literal().name());
            if (!claimedWords.add(nameKey)) {
                warnings.add("dropping '" + command.id() + "': the command word '"
                        + command.literal().name() + "' is already taken");
                continue;
            }
            accepted.add(command.withLiteral(trimAliases(command, claimedWords, warnings)));
        }
        return new Loaded(accepted, warnings);
    }

    private static CommandLiteral trimAliases(CustomCommand command, Set<String> claimedWords, List<String> warnings) {
        List<String> aliases = new ArrayList<>();
        for (String alias : command.literal().aliases()) {
            if (claimedWords.add(key(alias))) {
                aliases.add(alias);
            } else {
                warnings.add("dropping alias '" + alias + "' of '" + command.id() + "': already taken");
            }
        }
        Map<String, List<String>> localized = new LinkedHashMap<>();
        command.literal().localizedAliases().forEach((locale, words) -> {
            List<String> kept = new ArrayList<>();
            for (String word : words) {
                if (claimedWords.add(key(word))) {
                    kept.add(word);
                } else {
                    warnings.add(
                            "dropping " + locale + " alias '" + word + "' of '" + command.id() + "': already taken");
                }
            }
            if (!kept.isEmpty()) {
                localized.put(locale, kept);
            }
        });
        return new CommandLiteral(command.literal().name(), aliases, localized);
    }

    private static String key(String word) {
        return word.toLowerCase(Locale.ROOT);
    }

    public record Loaded(List<CustomCommand> commands, List<String> warnings) {

        public Loaded {
            commands = List.copyOf(Objects.requireNonNull(commands, "commands"));
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }

        public static Loaded empty() {
            return new Loaded(List.of(), List.of());
        }

        public Optional<CustomCommand> byId(String id) {
            Objects.requireNonNull(id, "id");
            return commands.stream()
                    .filter(command -> command.id().value().equals(id))
                    .findFirst();
        }

        public List<String> ids() {
            return commands.stream().map(command -> command.id().value()).toList();
        }

        public List<String> words() {
            Set<String> words = new LinkedHashSet<>();
            commands.forEach(command -> words.addAll(command.literal().allWords()));
            return List.copyOf(words);
        }
    }
}
