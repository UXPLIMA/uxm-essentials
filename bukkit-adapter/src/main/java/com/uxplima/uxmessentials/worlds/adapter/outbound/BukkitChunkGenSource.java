package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitChunkGenSource implements ChunkGenSource {

    private final Server server;

    public BukkitChunkGenSource(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public CompletableFuture<?> generate(WorldName world, int chunkX, int chunkZ) {
        Objects.requireNonNull(world, "world");
        @Nullable World w = server.getWorld(world.value());
        return w == null ? CompletableFuture.completedFuture(null) : w.getChunkAtAsync(chunkX, chunkZ);
    }
}
