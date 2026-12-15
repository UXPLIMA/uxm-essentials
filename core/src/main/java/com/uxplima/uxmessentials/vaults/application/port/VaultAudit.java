package com.uxplima.uxmessentials.vaults.application.port;

import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VaultAudit {

    void adminOpened(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index);

    void adminDeleted(PlayerRef actor, PlayerRef owner, UUID ownerUuid, int index);

    void purged(int count);
}
