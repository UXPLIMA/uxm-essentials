package com.uxplima.uxmessentials.guard.adapter.movement;

import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

public final class CommandWords {

    private CommandWords() {}

    public record Named(@Nullable String owner, Set<String> names) {
        public Named {
            names = Set.copyOf(names);
        }
    }

    public static boolean denies(String list, String typed, String args, Function<String, Named> lookup) {
        return matches(list, typed, args, lookup, false);
    }

    public static boolean allows(String list, String typed, String args, Function<String, Named> lookup) {
        return matches(list, typed, args, lookup, true);
    }

    private static boolean matches(
            String list, String typed, String args, Function<String, Named> lookup, boolean sameOwner) {
        Named command = lookup.apply(typed);
        for (String raw : list.split(",", -1)) {
            String entry = raw.strip().replace('_', ' ').toLowerCase(Locale.ROOT);
            if (entry.isEmpty()) {
                continue;
            }
            int space = entry.indexOf(' ');
            String word = space < 0 ? entry : entry.substring(0, space);
            String wantedArgs = space < 0 ? "" : entry.substring(space + 1).strip();
            Named listed = lookup.apply(word);
            boolean named = sameOwner ? same(command, listed) : !Collections.disjoint(command.names(), listed.names());
            if (!named) {
                continue;
            }
            if (wantedArgs.isEmpty() || args.equals(wantedArgs) || args.startsWith(wantedArgs + " ")) {
                return true;
            }
        }
        return false;
    }

    public static boolean same(Named a, Named b) {
        return Objects.equals(a.owner(), b.owner()) && !Collections.disjoint(a.names(), b.names());
    }

    public static String bare(String word) {
        int colon = word.indexOf(':');
        return colon < 0 ? word : word.substring(colon + 1);
    }
}
