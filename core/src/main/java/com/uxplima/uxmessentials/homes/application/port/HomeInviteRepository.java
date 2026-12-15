package com.uxplima.uxmessentials.homes.application.port;

import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface HomeInviteRepository {

    Set<UUID> invites(PlayerRef owner, HomeSlot slot);

    void addInvite(PlayerRef owner, HomeSlot slot, UUID invited);

    void removeInvite(PlayerRef owner, HomeSlot slot, UUID invited);

    void removeAll(PlayerRef owner, HomeSlot slot);

    void removeAllForOwner(PlayerRef owner);
}
