package com.uxplima.uxmessentials.custommenus.adapter.inbound.command;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.ArgumentSpec;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record OpenCommandSpec(
        String name,
        List<String> aliases,
        Optional<String> permission,
        Optional<String> denyMessage,
        boolean consoleAllowed,
        List<ArgumentSpec> arguments,
        Optional<String> usage) {

    private static final Pattern COMMAND_WORD = Pattern.compile("[\\p{L}\\p{N}_-]+");

    public OpenCommandSpec {
        name = requireCommandWord(name);
        aliases = normaliseAliases(aliases, name);
        permission = Objects.requireNonNull(permission, "permission")
                .map(String::strip)
                .filter(node -> !node.isBlank());
        denyMessage = Objects.requireNonNull(denyMessage, "denyMessage").filter(line -> !line.isBlank());
        arguments = List.copyOf(Objects.requireNonNull(arguments, "arguments"));
        usage = Objects.requireNonNull(usage, "usage").map(String::strip).filter(line -> !line.isBlank());
    }

    public OpenCommandSpec(
            String name,
            List<String> aliases,
            Optional<String> permission,
            Optional<String> denyMessage,
            boolean consoleAllowed) {
        this(name, aliases, permission, denyMessage, consoleAllowed, List.of(), Optional.empty());
    }

    public OpenCommandSpec withName(String name) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    public OpenCommandSpec withAliases(List<String> aliases) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    public OpenCommandSpec withPermission(Optional<String> permission) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    public OpenCommandSpec withDenyMessage(Optional<String> denyMessage) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    public OpenCommandSpec withConsoleAllowed(boolean consoleAllowed) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    public OpenCommandSpec withUsage(Optional<String> usage) {
        return new OpenCommandSpec(name, aliases, permission, denyMessage, consoleAllowed, arguments, usage);
    }

    private static String requireCommandWord(String raw) {
        String normalised = Objects.requireNonNull(raw, "name").strip().toLowerCase(Locale.ROOT);
        if (!COMMAND_WORD.matcher(normalised).matches()) {
            throw new IllegalArgumentException("menu command name must be a single lowercase word: '" + raw + "'");
        }
        return normalised;
    }

    private static List<String> normaliseAliases(List<String> raw, String name) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String alias : Objects.requireNonNull(raw, "aliases")) {
            if (alias == null) {
                continue;
            }
            String normalised = alias.strip().toLowerCase(Locale.ROOT);
            if (COMMAND_WORD.matcher(normalised).matches() && !normalised.equals(name)) {
                unique.add(normalised);
            }
        }
        return List.copyOf(unique);
    }
}
