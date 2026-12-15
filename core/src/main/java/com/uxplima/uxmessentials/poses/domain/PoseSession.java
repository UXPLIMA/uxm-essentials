package com.uxplima.uxmessentials.poses.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.Nullable;

public record PoseSession(
        PlayerRef subject,
        PoseType type,
        Position returnLocation,
        String seatHandle,
        @Nullable PlayerRef target,
        Instant startedAt) {

    public PoseSession {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(returnLocation, "returnLocation");
        Objects.requireNonNull(seatHandle, "seatHandle");
        Objects.requireNonNull(startedAt, "startedAt");
        if (type == PoseType.PLAYER_SIT && target == null) {
            throw new IllegalArgumentException("a PLAYER_SIT session must carry a target");
        }
        if (type != PoseType.PLAYER_SIT && target != null) {
            throw new IllegalArgumentException("only a PLAYER_SIT session may carry a target: " + type);
        }
    }
}
