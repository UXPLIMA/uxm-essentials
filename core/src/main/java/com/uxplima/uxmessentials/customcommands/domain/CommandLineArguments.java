package com.uxplima.uxmessentials.customcommands.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommandLineArguments {

    public enum Line {
        PLAYER,
        PRIVILEGED
    }

    public record Refusal(String argument, boolean text) {

        public Refusal {
            Objects.requireNonNull(argument, "argument");
        }
    }

    public static final Set<String> TEXT_HEADS = Set.of(
            "broadcast",
            "message",
            "message-to",
            "whisper",
            "action-bar",
            "actionbar",
            "title",
            "toast",
            "broadcast-json",
            "broadcast-legacy");

    private static final Set<String> PLAYER_HEADS =
            Set.of("command", "command-random", "commandevent", "chat", "chat-as-player");

    public static final String RAW = "args";

    private static final Pattern TOKEN = Pattern.compile("%([^%\\s]+)%");

    private static final String NEVER_IN_A_WORD = "%@{}[]\"'\\";

    private CommandLineArguments() {}

    public static Optional<Line> lineOf(String head) {
        String key = head.strip().toLowerCase(Locale.ROOT);
        if (TEXT_HEADS.contains(key)) {
            return Optional.empty();
        }
        return Optional.of(PLAYER_HEADS.contains(key) ? Line.PLAYER : Line.PRIVILEGED);
    }

    public static Optional<Refusal> refused(CustomCommand command, Map<String, String> values) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(values, "values");
        for (ActionChain chain : List.of(command.actions(), command.requirementDeny())) {
            for (ActionStep step : chain.steps()) {
                Optional<Line> line = lineOf(head(step.token()));
                if (line.isEmpty()) {
                    continue;
                }
                Optional<Refusal> bad = refusedIn(step.token(), line.get(), command, values);
                if (bad.isPresent()) {
                    return bad;
                }
            }
        }
        return Optional.empty();
    }

    public static Map<String, String> fitFor(Line line, CustomCommand command, Map<String, String> values) {
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(values, "values");
        Map<String, String> fit = new LinkedHashMap<>();
        values.forEach((name, value) -> {
            if (fits(line, name, declared(command, name), value)) {
                fit.put(name, value);
            }
        });
        return fit;
    }

    private static Optional<Refusal> refusedIn(
            String token, Line line, CustomCommand command, Map<String, String> values) {
        Matcher matcher = TOKEN.matcher(token);
        while (matcher.find()) {
            String name = argumentName(matcher.group(1));
            Optional<CommandArgument> argument = declared(command, name);
            if (argument.isEmpty() && !RAW.equals(name)) {
                continue;
            }
            String value = values.get(name);
            if (value != null && !fits(line, name, argument, value)) {
                return Optional.of(new Refusal(name, asText(line, name, argument)));
            }
        }
        return Optional.empty();
    }

    private static Optional<CommandArgument> declared(CustomCommand command, String name) {
        return command.arguments().stream()
                .filter(candidate -> candidate.name().equals(name))
                .findFirst();
    }

    private static boolean fits(Line line, String name, Optional<CommandArgument> argument, String value) {
        if (!asText(line, name, argument)) {
            return fitsWord(value);
        }
        return line == Line.PRIVILEGED ? fitsText(value) && value.indexOf('%') < 0 : fitsText(value);
    }

    private static boolean asText(Line line, String name, Optional<CommandArgument> argument) {
        boolean optedIn = argument.map(CommandArgument::textInCommands).orElse(false);
        return switch (line) {
            case PRIVILEGED -> optedIn;
            case PLAYER ->
                optedIn
                        || argument.map(CommandArgument::rest).orElse(false)
                        || (argument.isEmpty() && RAW.equals(name));
        };
    }

    private static String argumentName(String token) {
        if (token.startsWith("argument_")) {
            return token.substring("argument_".length());
        }
        if (token.startsWith("arg_")) {
            return token.substring("arg_".length());
        }
        return token;
    }

    static boolean fitsWord(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (Character.isWhitespace(character)
                    || Character.isSpaceChar(character)
                    || NEVER_IN_A_WORD.indexOf(character) >= 0
                    || breaksTheLine(character)) {
                return false;
            }
        }
        return true;
    }

    static boolean fitsText(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (breaksTheLine(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean breaksTheLine(char character) {
        return Character.isISOControl(character) || character == ' ' || character == ' ';
    }

    private static String head(String token) {
        int colon = token.indexOf(':');
        return colon < 0 ? token : token.substring(0, colon);
    }
}
