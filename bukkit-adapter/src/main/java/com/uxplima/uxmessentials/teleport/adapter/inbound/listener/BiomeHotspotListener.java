package com.uxplima.uxmessentials.teleport.adapter.inbound.listener;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.BiomeHotspots;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BiomeHotspotListener implements Listener {

    private static final int[] SAMPLE_OFFSETS = {4, 12};

    private final BiomeHotspots hotspots;
    private final int maxSeenChunks;
    private final Set<ChunkKey> seen = ConcurrentHashMap.newKeySet();

    public BiomeHotspotListener(BiomeHotspots hotspots, int maxSeenChunks) {
        this.hotspots = Objects.requireNonNull(hotspots, "hotspots");
        if (maxSeenChunks < 1) {
            throw new IllegalArgumentException("maxSeenChunks must be >= 1: " + maxSeenChunks);
        }
        this.maxSeenChunks = maxSeenChunks;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        World world = event.getWorld();
        if (!markSeen(new ChunkKey(world.getUID(), chunk.getX(), chunk.getZ()))) {
            return;
        }
        recordBiomes(world, chunk.getX(), chunk.getZ());
    }

    private boolean markSeen(ChunkKey key) {
        if (seen.size() >= maxSeenChunks) {
            seen.clear();
        }
        return seen.add(key);
    }

    private void recordBiomes(World world, int chunkX, int chunkZ) {
        WorldRef worldRef = new WorldRef(world.getUID(), world.getName());
        Set<BiomeName> distinct = new HashSet<>();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        for (int dx : SAMPLE_OFFSETS) {
            for (int dz : SAMPLE_OFFSETS) {
                distinct.add(biomeAt(world, baseX + dx, baseZ + dz));
            }
        }
        for (BiomeName biome : distinct) {
            hotspots.record(worldRef, biome, chunkX, chunkZ);
        }
    }

    private static BiomeName biomeAt(World world, int blockX, int blockZ) {
        int y = world.getHighestBlockYAt(blockX, blockZ);
        return BiomeName.of(world.getBiome(blockX, y, blockZ).getKey().getKey());
    }

    private record ChunkKey(UUID world, int x, int z) {}
}
