package com.uxplima.uxmessentials.guard.domain.engine;

final class Column {

    private final Cell[] cells;

    Column(Cell[] cells) {
        this.cells = cells;
    }

    RegionSet at(int x, int y, int z, int minSection, int maxSection, WorldIndex index) {
        int section = Math.max(minSection, Math.min(maxSection, y >> 4));
        return cells[section - minSection].at(x, y, z, index);
    }
}
