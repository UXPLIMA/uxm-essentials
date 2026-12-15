package com.uxplima.uxmessentials.vaults.application.port;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;

@FunctionalInterface
public interface VaultItemReceiver {

    Optional<Receipt> give(PlayerRef owner, VaultContents items);

    record Receipt(int given, VaultContents leftover, int leftoverCount) {

        public Receipt {
            Objects.requireNonNull(leftover, "leftover");
        }
    }
}
