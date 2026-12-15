package com.uxplima.uxmessentials.shared.application.networkpresence;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public record RosterMember(PlayerRef player, PresenceTraits traits) {

    public RosterMember {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(traits, "traits");
    }
}
