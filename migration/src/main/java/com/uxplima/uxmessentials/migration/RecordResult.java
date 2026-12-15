package com.uxplima.uxmessentials.migration;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record RecordResult(RecordOutcome outcome, List<String> notes) {

    public RecordResult {
        Objects.requireNonNull(outcome, "outcome");
        notes = List.copyOf(Objects.requireNonNull(notes, "notes"));
        for (String note : notes) {
            if (note.isBlank() || note.chars().anyMatch(Character::isWhitespace) || note.indexOf('=') < 1) {
                throw new IllegalArgumentException("an audit note is one key=value field without spaces: " + note);
            }
        }
    }

    public static RecordResult of(RecordOutcome outcome) {
        return new RecordResult(outcome, List.of());
    }
}
