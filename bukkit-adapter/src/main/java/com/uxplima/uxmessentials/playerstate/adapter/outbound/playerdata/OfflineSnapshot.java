package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class OfflineSnapshot<I> {

    private final @Nullable SaveOutcome problem;
    private final @Nullable I[] items;
    private final @Nullable StoredSlots stored;
    private final boolean editable;

    private OfflineSnapshot(
            @Nullable SaveOutcome problem, @Nullable I[] items, @Nullable StoredSlots stored, boolean editable) {
        this.problem = problem;
        this.items = items;
        this.stored = stored;
        this.editable = editable;
    }

    public static <I> OfflineSnapshot<I> found(@Nullable I[] items, StoredSlots stored, boolean editable) {
        return new OfflineSnapshot<>(
                null,
                Objects.requireNonNull(items, "items").clone(),
                Objects.requireNonNull(stored, "stored"),
                editable);
    }

    public static <I> OfflineSnapshot<I> unreadable(SaveOutcome reason, @Nullable I[] empty) {
        return new OfflineSnapshot<>(Objects.requireNonNull(reason, "reason"), Arrays.copyOf(empty, 0), null, false);
    }

    public Optional<SaveOutcome> problem() {
        return Optional.ofNullable(problem);
    }

    public @Nullable I[] items() {
        return items.clone();
    }

    public boolean editable() {
        return editable;
    }

    public StoredSlots stored() {
        return Objects.requireNonNull(stored, "a snapshot that was not read has nothing to save against");
    }
}
