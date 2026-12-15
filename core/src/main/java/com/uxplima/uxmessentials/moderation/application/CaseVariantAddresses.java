package com.uxplima.uxmessentials.moderation.application;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;

public final class CaseVariantAddresses implements CaseVariantSanctions.AddressLinks {

    static final int MOST_ADDRESSES = 64;

    private final IpHistoryStore store;
    private final IpTokens tokens;
    private final AddressFilter filter;
    private final int busyAfter;

    public CaseVariantAddresses(IpHistoryStore store, IpTokens tokens, AddressFilter filter, int busyAfter) {
        this.store = Objects.requireNonNull(store, "store");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.filter = Objects.requireNonNull(filter, "filter");
        if (busyAfter < 1) {
            throw new IllegalArgumentException("busyAfter must be at least 1: " + busyAfter);
        }
        this.busyAfter = busyAfter;
    }

    @Override
    public Set<UUID> sharing(UUID account, Optional<String> address) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(address, "address");
        Set<String> telling = new HashSet<>();
        for (IpHistoryStore.UsedAddress used : store.usedBy(account, MOST_ADDRESSES)) {
            String raw = used.address();
            if (raw != null && filter.counts(raw)) {
                telling.add(used.token());
            }
        }
        address.filter(filter::counts).ifPresent(current -> telling.add(tokens.tokenFor(current)));
        if (telling.isEmpty()) {
            return Set.of();
        }
        Set<String> quiet = store.quietTokens(telling, busyAfter);
        if (quiet.isEmpty()) {
            return Set.of();
        }
        Set<UUID> sharing = new HashSet<>(store.accountsOnTokens(quiet, quiet.size() * busyAfter));
        sharing.remove(account);
        return Set.copyOf(sharing);
    }
}
