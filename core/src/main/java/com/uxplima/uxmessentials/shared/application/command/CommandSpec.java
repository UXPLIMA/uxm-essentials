package com.uxplima.uxmessentials.shared.application.command;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;

public record CommandSpec(String id, String name, List<String> aliases, String permission, Optional<ModuleId> owner) {

    private static final Pattern LITERAL = Pattern.compile("[a-z0-9]+");

    public CommandSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(owner, "owner");
        aliases = List.copyOf(aliases);
        requireLiteral(id);
        requireLiteral(name);
        Set<String> seen = new HashSet<>();
        seen.add(name);
        for (String alias : aliases) {
            requireLiteral(alias);
            if (!seen.add(alias)) {
                throw new IllegalArgumentException("command " + id + " lists " + alias + " twice");
            }
        }
        if (!permission.startsWith(SharedPermissions.NAMESPACE)) {
            throw new IllegalArgumentException("command " + id + " is gated outside the uxmessentials space");
        }
    }

    public static CommandSpec of(ModuleId owner, String name, String permission, String... aliases) {
        return new CommandSpec(name, name, List.of(aliases), permission, Optional.of(owner));
    }

    public static CommandSpec named(ModuleId owner, String id, String name, String permission, String... aliases) {
        return new CommandSpec(id, name, List.of(aliases), permission, Optional.of(owner));
    }

    public static CommandSpec shared(String name, String permission, String... aliases) {
        return new CommandSpec(name, name, List.of(aliases), permission, Optional.empty());
    }

    public String area() {
        return owner.map(ModuleId::value).orElse("shared");
    }

    public List<String> literals() {
        return Stream.concat(Stream.of(name), aliases.stream()).toList();
    }

    private static void requireLiteral(String literal) {
        if (!LITERAL.matcher(literal).matches()) {
            throw new IllegalArgumentException(
                    "a command literal is lower-case letters and digits: " + literal.toLowerCase(Locale.ROOT));
        }
    }
}
