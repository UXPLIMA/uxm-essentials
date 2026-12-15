package com.uxplima.uxmessentials.vote.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.jspecify.annotations.Nullable;

public record VoterNameRules(int maxLength, Optional<Pattern> pattern) {

    public VoterNameRules {
        if (maxLength < 1) {
            throw new IllegalArgumentException("maxLength must be at least 1, got " + maxLength);
        }
        Objects.requireNonNull(pattern, "pattern");
    }

    public boolean isValid(@Nullable String name) {
        return name != null
                && !name.isBlank()
                && !name.equals("null")
                && name.length() <= maxLength
                && (pattern.isEmpty() || pattern.get().matcher(name).matches());
    }

    public static VoterNameRules of(int maxLength, String patternOrBlank) {
        if (patternOrBlank == null || patternOrBlank.isBlank()) {
            return new VoterNameRules(maxLength, Optional.empty());
        }
        try {
            return new VoterNameRules(maxLength, Optional.of(Pattern.compile(patternOrBlank)));
        } catch (PatternSyntaxException malformed) {
            return new VoterNameRules(maxLength, Optional.empty());
        }
    }
}
