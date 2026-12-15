package com.uxplima.uxmessentials.trade.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.vaults.domain.VaultContents;

public interface TradeItemReturns {

    void keep(UUID owner, VaultContents items);

    List<Kept> claimable(UUID owner);

    boolean claim(String id, String claimant);

    boolean finish(String id, String claimant, VaultContents rest);

    void release(String id, String claimant);

    record Kept(String id, VaultContents items) {

        public Kept {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(items, "items");
        }
    }
}
