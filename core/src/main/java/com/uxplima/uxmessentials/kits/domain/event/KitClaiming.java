package com.uxplima.uxmessentials.kits.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record KitClaiming(KitId kit, PlayerRef recipient, PlayerRef actor) implements KitProposal {

    public KitClaiming {
        Objects.requireNonNull(kit, "kit");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(actor, "actor");
    }
}
