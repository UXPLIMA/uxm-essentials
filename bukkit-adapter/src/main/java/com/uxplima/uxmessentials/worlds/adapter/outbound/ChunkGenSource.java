package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ChunkGenSource {

    CompletableFuture<?> generate(WorldName world, int chunkX, int chunkZ);
}
