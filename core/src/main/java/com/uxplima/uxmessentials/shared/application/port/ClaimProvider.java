package com.uxplima.uxmessentials.shared.application.port;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ClaimProvider {

    boolean active();

    Optional<ClaimLookup> claimAt(WorldRef world, int blockX, int blockZ);

    @NullMarked
    interface ClaimLookup {

        boolean isTrusted(UUID player);

        boolean isBanned(UUID player);

        default boolean isOwner(UUID player) {
            Objects.requireNonNull(player, "player");
            return isTrusted(player);
        }

        default Optional<UUID> owner() {
            return Optional.empty();
        }
    }
}
