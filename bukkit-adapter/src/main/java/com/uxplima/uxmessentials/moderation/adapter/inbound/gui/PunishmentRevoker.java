package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface PunishmentRevoker {

    void revoke(PlayerRef actor, PlayerRef target, PunishmentKind kind);
}
