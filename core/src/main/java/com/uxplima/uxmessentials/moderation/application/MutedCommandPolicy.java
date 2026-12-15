package com.uxplima.uxmessentials.moderation.application;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.moderation.application.port.CommandNames;
import org.jspecify.annotations.Nullable;

public final class MutedCommandPolicy {

    private final Set<String> blocked;
    private final Set<String> allowed;
    private final CommandNames names;
    private final AtomicLong generation = new AtomicLong();
    private volatile @Nullable Resolved listedNames;

    public MutedCommandPolicy(Set<String> blockedCommands, Set<String> allowedCommands, CommandNames names) {
        this.blocked = words(Objects.requireNonNull(blockedCommands, "blockedCommands"));
        this.allowed = words(Objects.requireNonNull(allowedCommands, "allowedCommands"));
        this.names = Objects.requireNonNull(names, "names");
    }

    public boolean isBlocked(String label) {
        Objects.requireNonNull(label, "label");
        String typed = word(label);
        String bare = bare(typed);
        if (bare.isEmpty() || blocked.isEmpty() || allowed.contains(bare)) {
            return false;
        }
        if (blocked.contains(bare) || listedNames().contains(bare)) {
            return true;
        }
        return !Collections.disjoint(names.namesOf(typed), blocked);
    }

    public boolean isEmpty() {
        return blocked.isEmpty();
    }

    public void forgetCommandNames() {
        generation.incrementAndGet();
    }

    private Set<String> listedNames() {
        long current = generation.get();
        Resolved known = listedNames;
        if (known != null && known.generation() == current) {
            return known.names();
        }
        Set<String> resolved = new HashSet<>();
        for (String entry : blocked) {
            resolved.addAll(names.namesOf(entry));
        }
        Set<String> fresh = Set.copyOf(resolved);
        listedNames = new Resolved(current, fresh);
        return fresh;
    }

    private record Resolved(long generation, Set<String> names) {}

    private static Set<String> words(Set<String> entries) {
        return entries.stream()
                .filter(Objects::nonNull)
                .map(entry -> bare(word(entry)))
                .filter(label -> !label.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String word(String label) {
        String trimmed = label.trim();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private static String bare(String word) {
        int colon = word.indexOf(':');
        return colon < 0 ? word : word.substring(colon + 1);
    }
}
