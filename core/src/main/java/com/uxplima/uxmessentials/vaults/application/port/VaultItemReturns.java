package com.uxplima.uxmessentials.vaults.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.vaults.domain.VaultContents;

public interface VaultItemReturns {

    void keep(UUID owner, VaultContents items);

    List<Kept> kept(UUID owner);

    boolean claim(String id);

    record Kept(String id, VaultContents items) {

        public Kept {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(items, "items");
        }
    }
}
