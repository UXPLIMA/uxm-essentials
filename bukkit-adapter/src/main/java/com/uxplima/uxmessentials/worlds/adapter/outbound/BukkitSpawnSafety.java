package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.warps.adapter.outbound.BukkitWarpSafetyChecker;
import com.uxplima.uxmessentials.worlds.application.port.SpawnSafety;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitSpawnSafety implements SpawnSafety {

    private final BukkitWarpSafetyChecker blocks = new BukkitWarpSafetyChecker();

    @Override
    public boolean isSafe(Position position) {
        Objects.requireNonNull(position, "position");
        return blocks.isSafe(position);
    }
}
