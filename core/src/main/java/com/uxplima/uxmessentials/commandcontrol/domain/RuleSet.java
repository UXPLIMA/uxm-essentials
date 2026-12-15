package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class RuleSet {

    public enum Decision {
        ALLOW,
        DENY
    }

    private final RuleMode mode;
    private final CommandList defaultCommands;
    private final Map<String, CommandList> groupCommands;
    private final String bypassPermission;

    private RuleSet(
            RuleMode mode,
            CommandList defaultCommands,
            Map<String, CommandList> groupCommands,
            String bypassPermission) {
        this.mode = mode;
        this.defaultCommands = defaultCommands;
        this.groupCommands = groupCommands;
        this.bypassPermission = bypassPermission;
    }

    public static RuleSet of(
            RuleMode mode,
            List<String> defaultCommands,
            Map<String, List<String>> groupCommands,
            String bypassPermission) {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(defaultCommands, "defaultCommands");
        Objects.requireNonNull(groupCommands, "groupCommands");
        if (bypassPermission == null || bypassPermission.isBlank()) {
            throw new IllegalArgumentException("bypassPermission must be non-blank");
        }
        Map<String, CommandList> groups = new LinkedHashMap<>();
        groupCommands.forEach((group, list) -> {
            Objects.requireNonNull(group, "group name");
            groups.put(normalize(group), CommandList.of(list));
        });
        return new RuleSet(mode, CommandList.of(defaultCommands), Map.copyOf(groups), bypassPermission);
    }

    public Decision decide(String command, PlayerFacts facts) {
        return explain(command, facts).decision();
    }

    public RuleVerdict explain(String command, PlayerFacts facts) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(facts, "facts");
        List<String> words = words(command);
        String root = words.isEmpty() ? "" : words.getFirst();
        if (facts.hasPermission(bypassPermission)) {
            return new RuleVerdict(root, mode, Decision.ALLOW, RuleVerdict.Reason.BYPASS, Optional.empty());
        }
        Optional<String> group = facts.group();
        boolean listed = listFor(group).listed(words);
        Decision decision =
                switch (mode) {
                    case WHITELIST -> listed ? Decision.ALLOW : Decision.DENY;
                    case BLACKLIST -> listed ? Decision.DENY : Decision.ALLOW;
                };
        RuleVerdict.Reason reason = listed ? RuleVerdict.Reason.LISTED : RuleVerdict.Reason.UNLISTED;
        return new RuleVerdict(root, mode, decision, reason, listOwner(group));
    }

    public RuleVerdict explain(String command, PlayerFacts facts, boolean foldNamespace) {
        RuleVerdict asked = explain(command, facts);
        if (!asked.allowed() || !foldNamespace) {
            return asked;
        }
        return bareCommand(command)
                .map(bare -> explain(bare, facts))
                .filter(bare -> !bare.allowed())
                .orElse(asked);
    }

    public boolean visible(String command, PlayerFacts facts, boolean foldNamespace) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(facts, "facts");
        if (!visible(command, facts)) {
            return false;
        }
        return !foldNamespace
                || bareCommand(command).map(bare -> visible(bare, facts)).orElse(true);
    }

    private boolean visible(String command, PlayerFacts facts) {
        if (explain(command, facts).allowed()) {
            return true;
        }
        return listFor(facts.group()).opensBelow(words(command), mode == RuleMode.BLACKLIST);
    }

    public boolean namesArgumentsOf(String root, PlayerFacts facts, boolean foldNamespace) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(facts, "facts");
        CommandList list = listFor(facts.group());
        if (list.namesArgumentsOf(normalize(root))) {
            return true;
        }
        return foldNamespace && bareCommand(root).map(list::namesArgumentsOf).orElse(false);
    }

    public boolean isInert() {
        return mode == RuleMode.BLACKLIST
                && defaultCommands.isEmpty()
                && groupCommands.values().stream().allMatch(CommandList::isEmpty);
    }

    private Optional<String> listOwner(Optional<String> group) {
        return group.map(RuleSet::normalize).filter(groupCommands::containsKey);
    }

    private CommandList listFor(Optional<String> group) {
        Objects.requireNonNull(group, "group");
        return group.map(name -> groupCommands.getOrDefault(normalize(name), defaultCommands))
                .orElse(defaultCommands);
    }

    private static Optional<String> bareCommand(String command) {
        List<String> words = words(command);
        if (words.isEmpty()) {
            return Optional.empty();
        }
        return NamespaceBypassRule.bareRoot(words.getFirst()).map(root -> {
            List<String> bare = new ArrayList<>(words);
            bare.set(0, root);
            return String.join(" ", bare);
        });
    }

    private static List<String> words(String command) {
        String text = normalize(command);
        List<String> words = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char first = text.charAt(i);
            if (Character.isWhitespace(first)) {
                i++;
                continue;
            }
            StringBuilder word = new StringBuilder();
            if ((first == '"' || first == '\'') && !words.isEmpty()) {
                i++;
                boolean escaped = false;
                for (; i < text.length(); i++) {
                    char c = text.charAt(i);
                    if (escaped) {
                        word.append(c);
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == first) {
                        i++;
                        break;
                    } else {
                        word.append(c);
                    }
                }
            } else {
                for (; i < text.length() && !Character.isWhitespace(text.charAt(i)); i++) {
                    word.append(text.charAt(i));
                }
            }
            words.add(word.toString());
        }
        return List.copyOf(words);
    }

    private static String normalize(String label) {
        String trimmed = label.trim().toLowerCase(Locale.ROOT);
        return trimmed.startsWith("/") ? trimmed.substring(1).trim() : trimmed;
    }

    private record CommandList(Map<String, List<Entry>> byRoot) {

        static CommandList of(List<String> raw) {
            Objects.requireNonNull(raw, "raw");
            Map<String, List<Entry>> byRoot = new LinkedHashMap<>();
            for (String line : raw) {
                if (line == null || line.isBlank()) {
                    continue;
                }
                String entry = line.strip();
                boolean exception = entry.startsWith("!");
                List<String> words = words(exception ? entry.substring(1) : entry);
                if (!words.isEmpty()) {
                    byRoot.computeIfAbsent(words.getFirst(), ignored -> new ArrayList<>())
                            .add(new Entry(words.subList(1, words.size()), exception));
                }
            }
            Map<String, List<Entry>> frozen = new LinkedHashMap<>();
            byRoot.forEach((root, entries) -> frozen.put(root, List.copyOf(new LinkedHashSet<>(entries))));
            return new CommandList(Map.copyOf(frozen));
        }

        boolean isEmpty() {
            return byRoot.isEmpty();
        }

        boolean namesArgumentsOf(String root) {
            return byRoot.getOrDefault(root, List.of()).stream()
                    .anyMatch(entry -> !entry.args().isEmpty());
        }

        boolean listed(List<String> words) {
            if (words.isEmpty()) {
                return false;
            }
            List<String> args = words.subList(1, words.size());
            @Nullable Entry best = null;
            for (Entry entry : byRoot.getOrDefault(words.getFirst(), List.of())) {
                if (entry.covers(args)
                        && (best == null
                                || entry.args().size() > best.args().size()
                                || (entry.args().size() == best.args().size() && entry.exception()))) {
                    best = entry;
                }
            }
            return best != null && !best.exception();
        }

        boolean opensBelow(List<String> words, boolean exception) {
            if (words.isEmpty()) {
                return false;
            }
            List<String> args = words.subList(1, words.size());
            return byRoot.getOrDefault(words.getFirst(), List.of()).stream()
                    .anyMatch(entry -> entry.exception() == exception && entry.reachesPast(args));
        }
    }

    private record Entry(List<String> args, boolean exception) {

        Entry {
            args = List.copyOf(args);
        }

        boolean covers(List<String> typed) {
            return args.size() <= typed.size() && startsLike(typed, args.size());
        }

        boolean reachesPast(List<String> typed) {
            return args.size() > typed.size() && startsLike(typed, typed.size());
        }

        private boolean startsLike(List<String> typed, int count) {
            for (int i = 0; i < count; i++) {
                String expected = args.get(i);
                if (!expected.equals("*") && !expected.equals(typed.get(i))) {
                    return false;
                }
            }
            return true;
        }
    }
}
