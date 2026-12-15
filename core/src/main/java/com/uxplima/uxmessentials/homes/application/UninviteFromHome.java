package com.uxplima.uxmessentials.homes.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.homes.application.port.HomeInviteRepository;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class UninviteFromHome {

    private final HomeInviteRepository invites;
    private final Notifier notifier;

    public UninviteFromHome(HomeInviteRepository invites, Notifier notifier) {
        this.invites = Objects.requireNonNull(invites, "invites");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void uninvite(PlayerRef owner, HomeSlot slot, PlayerRef invited) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(invited, "invited");
        Map<String, String> placeholders =
                Map.of("player", invited.name(), "slot", Integer.toString(slot.displayNumber()));
        if (!invites.invites(owner, slot).contains(invited.uuid())) {
            notifier.send(owner, HomesMessageKey.HOME_NOT_INVITED, placeholders);
            return;
        }
        invites.removeInvite(owner, slot, invited.uuid());
        notifier.send(owner, HomesMessageKey.HOME_UNINVITED, placeholders);
    }
}
