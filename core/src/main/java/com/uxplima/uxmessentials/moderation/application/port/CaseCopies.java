package com.uxplima.uxmessentials.moderation.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface CaseCopies {

    CaseCopies NONE = new CaseCopies() {
        @Override
        public boolean copyMute(PlayerRef target, MuteState expected, MuteState copy, Instant at, Copy record) {
            return false;
        }

        @Override
        public boolean copyJail(PlayerRef target, JailState.Active copy, Instant at, Copy record) {
            return false;
        }

        @Override
        public List<Copy> heldBy(Collection<UUID> targets) {
            return List.of();
        }

        @Override
        public List<Copy> madeFrom(UUID origin, Kind kind) {
            return List.of();
        }
    };

    enum Kind {
        MUTE,
        JAIL
    }

    boolean copyMute(PlayerRef target, MuteState expected, MuteState copy, Instant at, Copy record);

    boolean copyJail(PlayerRef target, JailState.Active copy, Instant at, Copy record);

    List<Copy> heldBy(Collection<UUID> targets);

    List<Copy> madeFrom(UUID origin, Kind kind);

    record Copy(UUID target, Kind kind, UUID origin, Instant issuedAt) {

        public Copy {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(origin, "origin");
            Objects.requireNonNull(issuedAt, "issuedAt");
        }
    }
}
