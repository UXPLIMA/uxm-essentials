package com.uxplima.uxmessentials.worlds.domain;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

public record ChunkRegion(int centerChunkX, int centerChunkZ, int radius) {

    public ChunkRegion {
        if (radius < 0) {
            throw new IllegalArgumentException("radius must not be negative: " + radius);
        }
    }

    public long totalChunks() {
        long side = 2L * radius + 1;
        return side * side;
    }

    public Iterator<ChunkPos> spiral() {
        return new SpiralIterator();
    }

    private final class SpiralIterator implements Iterator<ChunkPos> {

        private int ring = 0;
        private int indexInRing = 0;
        private List<ChunkPos> currentRing = ringPerimeter(0);

        @Override
        public boolean hasNext() {
            return ring <= radius && indexInRing < currentRing.size();
        }

        @Override
        public ChunkPos next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            ChunkPos pos = currentRing.get(indexInRing++);
            if (indexInRing >= currentRing.size() && ring < radius) {
                ring++;
                indexInRing = 0;
                currentRing = ringPerimeter(ring);
            }
            return pos;
        }
    }

    private List<ChunkPos> ringPerimeter(int distance) {
        List<ChunkPos> ring = new ArrayList<>(distance == 0 ? 1 : 8 * distance);
        for (int dx = -distance; dx <= distance; dx++) {
            for (int dz = -distance; dz <= distance; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) == distance) {
                    ring.add(new ChunkPos(centerChunkX + dx, centerChunkZ + dz));
                }
            }
        }
        return ring;
    }
}
