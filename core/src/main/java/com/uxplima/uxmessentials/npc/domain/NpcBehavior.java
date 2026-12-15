package com.uxplima.uxmessentials.npc.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import org.jspecify.annotations.Nullable;

public record NpcBehavior(
        @Nullable String clickCommand,
        boolean lookAtPlayer,
        List<ClickAction> actions,
        long interactionCooldownMillis) {

    public NpcBehavior {
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        if (interactionCooldownMillis < 0) {
            throw new IllegalArgumentException(
                    "interactionCooldownMillis must not be negative, was " + interactionCooldownMillis);
        }
    }

    public NpcBehavior(@Nullable String clickCommand, boolean lookAtPlayer, List<ClickAction> actions) {
        this(clickCommand, lookAtPlayer, actions, 0L);
    }

    static NpcBehavior defaults() {
        return new NpcBehavior(null, true, List.of(), 0L);
    }

    NpcBehavior withClickCommand(@Nullable String newCommand) {
        return new NpcBehavior(newCommand, lookAtPlayer, actions, interactionCooldownMillis);
    }

    NpcBehavior withLookAtPlayer(boolean newLookAtPlayer) {
        return new NpcBehavior(clickCommand, newLookAtPlayer, actions, interactionCooldownMillis);
    }

    NpcBehavior withInteractionCooldownMillis(long newCooldownMillis) {
        return new NpcBehavior(clickCommand, lookAtPlayer, actions, newCooldownMillis);
    }

    NpcBehavior withActionAdded(ClickAction action) {
        Objects.requireNonNull(action, "action");
        List<ClickAction> updated = new ArrayList<>(actions);
        updated.add(action);
        return new NpcBehavior(clickCommand, lookAtPlayer, updated, interactionCooldownMillis);
    }

    NpcBehavior withActionRemovedAt(int index) {
        if (index < 0 || index >= actions.size()) {
            throw new IndexOutOfBoundsException("action index out of range: " + index);
        }
        List<ClickAction> updated = new ArrayList<>(actions);
        updated.remove(index);
        return new NpcBehavior(clickCommand, lookAtPlayer, updated, interactionCooldownMillis);
    }

    NpcBehavior withActionsCleared() {
        return new NpcBehavior(clickCommand, lookAtPlayer, List.of(), interactionCooldownMillis);
    }

    NpcBehavior withActionInsertedAt(int index, ClickAction action) {
        Objects.requireNonNull(action, "action");
        if (index < 0 || index > actions.size()) {
            throw new IndexOutOfBoundsException("action insert index out of range: " + index);
        }
        List<ClickAction> updated = new ArrayList<>(actions);
        updated.add(index, action);
        return new NpcBehavior(clickCommand, lookAtPlayer, updated, interactionCooldownMillis);
    }

    NpcBehavior withActionSetAt(int index, ClickAction action) {
        Objects.requireNonNull(action, "action");
        if (index < 0 || index >= actions.size()) {
            throw new IndexOutOfBoundsException("action index out of range: " + index);
        }
        List<ClickAction> updated = new ArrayList<>(actions);
        updated.set(index, action);
        return new NpcBehavior(clickCommand, lookAtPlayer, updated, interactionCooldownMillis);
    }

    NpcBehavior withActionMoved(int from, int to) {
        if (from < 0 || from >= actions.size() || to < 0 || to >= actions.size()) {
            throw new IndexOutOfBoundsException("action move index out of range: " + from + " -> " + to);
        }
        List<ClickAction> updated = new ArrayList<>(actions);
        ClickAction moved = updated.remove(from);
        updated.add(to, moved);
        return new NpcBehavior(clickCommand, lookAtPlayer, updated, interactionCooldownMillis);
    }

    boolean hasClickCommand() {
        return clickCommand != null && !clickCommand.isBlank();
    }

    boolean hasActions() {
        return !actions.isEmpty();
    }

    boolean hasInteractionCooldown() {
        return interactionCooldownMillis > 0;
    }
}
