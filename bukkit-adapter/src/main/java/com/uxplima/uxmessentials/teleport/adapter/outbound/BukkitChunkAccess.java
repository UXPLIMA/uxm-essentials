package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.ChunkAccess;
import com.uxplima.uxmessentials.teleport.application.port.ProtectedLand;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.BlockTypeName;
import com.uxplima.uxmessentials.teleport.domain.SafeCandidate;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitChunkAccess implements ChunkAccess {

    private final Server server;
    private final Logger log;
    private final ProtectedLand protectedLand;

    public BukkitChunkAccess(Server server, Logger log, ProtectedLand protectedLand) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
        this.protectedLand = Objects.requireNonNull(protectedLand, "protectedLand");
    }

    @Override
    public CompletableFuture<Optional<SafeCandidate>> probe(SafeSearchArea area, int blockX, int blockZ) {
        Objects.requireNonNull(area, "area");
        CompletableFuture<Optional<SafeCandidate>> result = new CompletableFuture<>();
        World world = server.getWorld(area.world().uid());
        if (world == null) {
            result.complete(Optional.empty());
            return result;
        }
        int cx = blockX >> 4;
        int cz = blockZ >> 4;
        boolean wasLoaded = world.isChunkLoaded(cx, cz);
        var ignored = world.getChunkAtAsync(cx, cz, true)
                .whenComplete((chunk, error) ->
                        complete(result, area.world(), world, chunk, error, blockX, blockZ, cx, cz, wasLoaded));
        return result;
    }

    void complete(
            CompletableFuture<Optional<SafeCandidate>> result,
            WorldRef worldRef,
            World world,
            @Nullable Chunk chunk,
            @Nullable Throwable error,
            int blockX,
            int blockZ,
            int cx,
            int cz,
            boolean wasLoaded) {
        try {
            result.complete(candidateFrom(worldRef, world, chunk, error, blockX, blockZ));
        } catch (RuntimeException failure) {
            log.error("event=rtp_chunk_probe_failed", failure);
            result.complete(Optional.empty());
        } finally {
            releaseIfProbed(world, cx, cz, wasLoaded);
        }
    }

    private Optional<SafeCandidate> candidateFrom(
            WorldRef worldRef, World world, @Nullable Chunk chunk, @Nullable Throwable error, int blockX, int blockZ) {
        if (error != null) {
            log.error("event=rtp_chunk_probe_failed", error);
            return Optional.empty();
        }
        if (chunk == null) {
            return Optional.empty();
        }
        ChunkSnapshot snapshot = chunk.getChunkSnapshot(true, true, false);
        return Optional.of(
                readCandidate(worldRef, snapshot, world.getMinHeight(), world.getMaxHeight(), blockX, blockZ));
    }

    SafeCandidate readCandidate(
            WorldRef worldRef, ChunkSnapshot snapshot, int minHeight, int maxHeight, int blockX, int blockZ) {
        int lx = blockX & 15;
        int lz = blockZ & 15;
        int groundY = highestNonAirY(snapshot, lx, lz, minHeight, maxHeight);
        Position position = new Position(worldRef, blockX + 0.5, groundY + 1.0, blockZ + 0.5, 0f, 0f);
        BiomeName biome =
                BiomeName.of(snapshot.getBiome(lx, groundY, lz).getKey().getKey());
        Material ground = materialAt(snapshot, lx, groundY, lz, minHeight, maxHeight);
        boolean standingSafe = standingSafe(snapshot, ground, lx, groundY, lz, minHeight, maxHeight);
        boolean insideClaim = protectedLand.isProtected(position);
        BlockTypeName landing = BlockTypeName.of(ground.getKey().getKey());
        return new SafeCandidate(position, biome, standingSafe, insideClaim, landing);
    }

    void releaseIfProbed(World world, int cx, int cz, boolean wasLoaded) {
        if (!wasLoaded) {
            world.unloadChunkRequest(cx, cz);
        }
    }

    private static boolean standingSafe(
            ChunkSnapshot snapshot, Material ground, int lx, int groundY, int lz, int minHeight, int maxHeight) {
        Material feet = materialAt(snapshot, lx, groundY + 1, lz, minHeight, maxHeight);
        Material head = materialAt(snapshot, lx, groundY + 2, lz, minHeight, maxHeight);
        return ground.isSolid() && !isLiquid(ground) && feet.isAir() && head.isAir();
    }

    private static int highestNonAirY(ChunkSnapshot snapshot, int lx, int lz, int minHeight, int maxHeight) {
        for (int y = maxHeight - 1; y >= minHeight; y--) {
            if (!snapshot.getBlockType(lx, y, lz).isAir()) {
                return y;
            }
        }
        return minHeight;
    }

    private static Material materialAt(ChunkSnapshot snapshot, int lx, int y, int lz, int minHeight, int maxHeight) {
        if (y < minHeight || y >= maxHeight) {
            return Material.AIR;
        }
        return snapshot.getBlockType(lx, y, lz);
    }

    private static boolean isLiquid(Material material) {
        return material == Material.WATER || material == Material.LAVA;
    }
}
