package com.uxplima.uxmessentials.vaults.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;

@FunctionalInterface
public interface VaultItemHandBack {

    void handBack(PlayerRef owner, VaultContents items);
}
