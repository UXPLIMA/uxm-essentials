package com.uxplima.uxmessentials.tablist.domain;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record TablistRosterGroup(String id, List<TablistSlotRange> ranges, DisplayCondition condition, String text) {

    public TablistRosterGroup {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ranges, "ranges");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(text, "text");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a tablist roster group id cannot be blank");
        }
        if (ranges.isEmpty()) {
            throw new IllegalArgumentException("tablist roster group '" + id + "' must own at least one slot range");
        }
        ranges = List.copyOf(ranges);
    }

    public TablistPlayerGroup placement() {
        return new TablistPlayerGroup(id, ranges);
    }

    public List<Integer> slots() {
        return placement().slots();
    }
}
