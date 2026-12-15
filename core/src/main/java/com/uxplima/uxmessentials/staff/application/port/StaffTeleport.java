package com.uxplima.uxmessentials.staff.application.port;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface StaffTeleport {

    StaffTeleport NONE = (staff, target) -> CompletableFuture.completedFuture(false);

    CompletionStage<Boolean> teleportTo(PlayerRef staff, PlayerRef target);

    default boolean teleportElsewhere(PlayerRef staff, String target) {
        return false;
    }
}
