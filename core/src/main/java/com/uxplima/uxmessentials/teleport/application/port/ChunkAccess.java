package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.teleport.domain.SafeCandidate;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;

public interface ChunkAccess {

    CompletableFuture<Optional<SafeCandidate>> probe(SafeSearchArea area, int blockX, int blockZ);
}
