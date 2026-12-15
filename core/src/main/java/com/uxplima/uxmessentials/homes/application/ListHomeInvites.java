package com.uxplima.uxmessentials.homes.application;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.homes.application.port.HomeInviteRepository;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListHomeInvites {

    private final HomeInviteRepository invites;

    public ListHomeInvites(HomeInviteRepository invites) {
        this.invites = Objects.requireNonNull(invites, "invites");
    }

    public Set<UUID> of(PlayerRef owner, HomeSlot slot) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        return invites.invites(owner, slot);
    }
}
