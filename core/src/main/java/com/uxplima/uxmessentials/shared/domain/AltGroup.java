package com.uxplima.uxmessentials.shared.domain;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record AltGroup(UUID account, Set<UUID> alts) {

    public AltGroup(UUID account, Set<UUID> alts) {
        this.account = Objects.requireNonNull(account, "account");
        Objects.requireNonNull(alts, "alts");
        this.alts = Set.copyOf(alts);
    }

    public boolean isEmpty() {
        return alts.isEmpty();
    }

    public static AltGroup of(UUID account, Collection<IpAssociation> associations) {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(associations, "associations");
        Set<String> ownTokens = associations.stream()
                .filter(link -> link.account().equals(account))
                .map(IpAssociation::ipToken)
                .collect(Collectors.toUnmodifiableSet());
        Set<UUID> alts = associations.stream()
                .filter(link -> ownTokens.contains(link.ipToken()))
                .map(IpAssociation::account)
                .filter(other -> !other.equals(account))
                .collect(Collectors.toUnmodifiableSet());
        return new AltGroup(account, alts);
    }
}
