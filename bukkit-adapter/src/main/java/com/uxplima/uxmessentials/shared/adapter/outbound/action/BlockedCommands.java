package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BlockedCommands {

    private final Set<String> blocked;

    private BlockedCommands(Set<String> blocked) {
        this.blocked = blocked;
    }

    public static BlockedCommands of(List<String> labels) {
        Objects.requireNonNull(labels, "labels");
        Set<String> normalized = labels.stream()
                .map(BlockedCommands::label)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        return new BlockedCommands(normalized);
    }

    public boolean isBlocked(String command) {
        Objects.requireNonNull(command, "command");
        return blocked.contains(label(command));
    }

    public boolean isEmpty() {
        return blocked.isEmpty();
    }

    private static String label(String command) {
        String trimmed = command.strip();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        int space = trimmed.indexOf(' ');
        String word = space < 0 ? trimmed : trimmed.substring(0, space);
        return word.toLowerCase(Locale.ROOT);
    }
}
