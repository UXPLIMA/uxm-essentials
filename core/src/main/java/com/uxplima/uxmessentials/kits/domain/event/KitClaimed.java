package com.uxplima.uxmessentials.kits.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record KitClaimed(KitId kit, PlayerRef recipient, PlayerRef actor, Instant at) implements KitEvent {

    public KitClaimed {
        Objects.requireNonNull(kit, "kit");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
    }
}
