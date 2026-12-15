package com.uxplima.uxmessentials.shared.application;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;

public final class IpAlts {

    private final IpHistoryStore store;
    private final IpTokens tokens;
    private final RelayAddresses relays;

    public IpAlts(IpHistoryStore store, IpTokens tokens) {
        this(store, tokens, RelayAddresses.LOOPBACK);
    }

    public IpAlts(IpHistoryStore store, IpTokens tokens, RelayAddresses relays) {
        this.store = Objects.requireNonNull(store, "store");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.relays = Objects.requireNonNull(relays, "relays");
    }

    public boolean isRelay(String address) {
        return relays.isRelay(address);
    }

    public List<UUID> onAddress(String address, UUID exclude) {
        Objects.requireNonNull(address, "address");
        Objects.requireNonNull(exclude, "exclude");
        if (relays.isRelay(address)) {
            return List.of();
        }
        return store.accountsOnToken(tokens.tokenFor(address)).stream()
                .filter(account -> !account.equals(exclude))
                .sorted(Comparator.comparing(UUID::toString))
                .toList();
    }
}
