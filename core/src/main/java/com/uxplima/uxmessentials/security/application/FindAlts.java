package com.uxplima.uxmessentials.security.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.domain.AltGroup;

public final class FindAlts {

    private final IpHistoryStore store;

    public FindAlts(IpHistoryStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public AltGroup find(UUID account) {
        Objects.requireNonNull(account, "account");
        return AltGroup.of(account, store.sharingTokenWith(account));
    }
}
