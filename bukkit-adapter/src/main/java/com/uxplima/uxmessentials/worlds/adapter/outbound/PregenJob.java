package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.time.Instant;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.kyori.adventure.bossbar.BossBar;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.domain.ChunkPos;
import com.uxplima.uxmessentials.worlds.domain.ChunkRegion;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class PregenJob {

    private final PlayerRef initiator;
    private final WorldName world;
    private final ChunkRegion region;
    private final Iterator<ChunkPos> iterator;
    private final AtomicLong done;
    private final AtomicInteger inFlight;
    private final BossBar bossBar;
    private final Instant start;

    private @Nullable AutoCloseable handle;

    PregenJob(
            PlayerRef initiator,
            WorldName world,
            ChunkRegion region,
            Iterator<ChunkPos> iterator,
            BossBar bossBar,
            Instant start) {
        this.initiator = Objects.requireNonNull(initiator, "initiator");
        this.world = Objects.requireNonNull(world, "world");
        this.region = Objects.requireNonNull(region, "region");
        this.iterator = Objects.requireNonNull(iterator, "iterator");
        this.bossBar = Objects.requireNonNull(bossBar, "bossBar");
        this.start = Objects.requireNonNull(start, "start");
        this.done = new AtomicLong();
        this.inFlight = new AtomicInteger();
    }

    PlayerRef initiator() {
        return initiator;
    }

    WorldName world() {
        return world;
    }

    ChunkRegion region() {
        return region;
    }

    Iterator<ChunkPos> iterator() {
        return iterator;
    }

    AtomicLong done() {
        return done;
    }

    AtomicInteger inFlight() {
        return inFlight;
    }

    BossBar bossBar() {
        return bossBar;
    }

    Instant start() {
        return start;
    }

    @Nullable AutoCloseable handle() {
        return handle;
    }

    void handle(AutoCloseable value) {
        this.handle = Objects.requireNonNull(value, "value");
    }
}
