package com.uxplima.uxmessentials.shared.network;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BusSecret {

    public static final int MIN_LENGTH = 32;

    static final int MIN_DISTINCT = 8;

    static final int MAX_REPEATED_PATTERN = 16;

    private static final List<String> PLACEHOLDER_WORDS =
            List.of("openssl", "paste", "changeme", "change-me", "change_me", "example", "placeholder");

    private final String value;
    private final State state;

    private BusSecret(String value) {
        this.value = value;
        this.state = stateOf(value);
    }

    public static BusSecret of(String written) {
        return new BusSecret(Objects.requireNonNull(written, "written").strip());
    }

    public State state() {
        return state;
    }

    public boolean usable() {
        return state == State.USABLE;
    }

    byte[] key() {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return "BusSecret[" + state.name().toLowerCase(Locale.ROOT) + "]";
    }

    private static State stateOf(String value) {
        if (value.isEmpty()) {
            return State.BLANK;
        }
        if (value.length() < MIN_LENGTH) {
            return State.SHORT;
        }
        String folded = value.toLowerCase(Locale.ROOT);
        boolean template = value.startsWith("<") && value.endsWith(">");
        if (template || PLACEHOLDER_WORDS.stream().anyMatch(folded::contains)) {
            return State.PLACEHOLDER;
        }
        boolean weak = value.chars().distinct().count() < MIN_DISTINCT || repeatsAShortPattern(value);
        return weak ? State.WEAK : State.USABLE;
    }

    private static boolean repeatsAShortPattern(String value) {
        for (int period = 1; period <= MAX_REPEATED_PATTERN; period++) {
            if (value.regionMatches(period, value, 0, value.length() - period)) {
                return true;
            }
        }
        return false;
    }

    public enum State {
        BLANK,
        SHORT,
        PLACEHOLDER,
        WEAK,
        USABLE
    }
}
