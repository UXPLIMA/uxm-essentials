package com.uxplima.uxmessentials.tablist.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record TablistLayout(
        List<TablistFiller> fillers,
        List<TablistRosterGroup> groups,
        Optional<TablistSkinSource> skin,
        Direction direction,
        int gridRows,
        boolean exact) {

    public static final int COLUMNS = 4;

    public static final int DEFAULT_GRID_ROWS = 20;

    public static final int MAX_EXACT_SLOTS = 80;

    public static final int REAL_PLAYER_ORDER = Integer.MAX_VALUE;

    public enum Direction {
        COLUMNS,
        ROWS
    }

    public TablistLayout {
        Objects.requireNonNull(fillers, "fillers");
        Objects.requireNonNull(groups, "groups");
        Objects.requireNonNull(skin, "skin");
        Objects.requireNonNull(direction, "direction");
        if (gridRows <= 0) {
            throw new IllegalArgumentException("a tablist layout grid must have a positive row count, got " + gridRows);
        }
        if (exact && COLUMNS * gridRows > MAX_EXACT_SLOTS) {
            throw new IllegalArgumentException(
                    "an exact tablist layout cannot exceed " + MAX_EXACT_SLOTS + " cells, got " + COLUMNS * gridRows);
        }
        if (!groups.isEmpty() && !exact) {
            throw new IllegalArgumentException("a tablist roster group needs an exact grid to own its cells");
        }
        fillers = List.copyOf(fillers);
        groups = List.copyOf(groups);
    }

    public TablistLayout(List<TablistFiller> fillers, Direction direction, int gridRows) {
        this(fillers, List.of(), Optional.empty(), direction, gridRows, false);
    }

    public TablistLayout(List<TablistFiller> fillers, Direction direction, int gridRows, boolean exact) {
        this(fillers, List.of(), Optional.empty(), direction, gridRows, exact);
    }

    public TablistLayout(
            List<TablistFiller> fillers,
            List<TablistRosterGroup> groups,
            Direction direction,
            int gridRows,
            boolean exact) {
        this(fillers, groups, Optional.empty(), direction, gridRows, exact);
    }

    public static TablistLayout empty() {
        return new TablistLayout(List.of(), List.of(), Optional.empty(), Direction.COLUMNS, DEFAULT_GRID_ROWS, false);
    }

    public boolean isEmpty() {
        return fillers.isEmpty() && groups.isEmpty() && !exact;
    }

    public boolean hasGroups() {
        return !groups.isEmpty();
    }

    public TablistLayoutDesign design(String id) {
        List<TablistPlayerGroup> placements = new ArrayList<>(groups.size());
        for (TablistRosterGroup group : groups) {
            placements.add(group.placement());
        }
        return new TablistLayoutDesign(id, capacity(), direction, gridRows, fillers, placements);
    }

    public int capacity() {
        return COLUMNS * gridRows;
    }

    public static int slotToListOrder(int slot, Direction direction, int gridRows) {
        Objects.requireNonNull(direction, "direction");
        if (slot <= 0) {
            throw new IllegalArgumentException("a tablist slot must be strictly positive, got " + slot);
        }
        if (gridRows <= 0) {
            throw new IllegalArgumentException("a tablist grid must have a positive row count, got " + gridRows);
        }
        return REAL_PLAYER_ORDER - translateSlot(slot, direction, gridRows);
    }

    private static int translateSlot(int slot, Direction direction, int gridRows) {
        return switch (direction) {
            case COLUMNS -> slot;
            case ROWS -> (slot - 1) % COLUMNS * gridRows + (slot - 1) / COLUMNS + 1;
        };
    }

    public int realPlayerOrder() {
        return REAL_PLAYER_ORDER;
    }
}
