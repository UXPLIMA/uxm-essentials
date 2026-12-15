package com.uxplima.uxmessentials.teleport.domain;

public record HotspotChunk(int chunkX, int chunkZ) {

    public int centerBlockX() {
        return (chunkX << 4) + 8;
    }

    public int centerBlockZ() {
        return (chunkZ << 4) + 8;
    }
}
