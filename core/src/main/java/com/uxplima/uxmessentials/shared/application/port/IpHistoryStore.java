package com.uxplima.uxmessentials.shared.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.IpAssociation;
import org.jspecify.annotations.Nullable;

public interface IpHistoryStore {

    void record(UUID account, String ipToken, @Nullable String address, Instant seenAt);

    Set<UUID> accountsOnToken(String ipToken);

    List<IpAssociation> sharingTokenWith(UUID account);

    Set<String> addressesOf(UUID account);

    default List<UsedAddress> usedBy(UUID account, int limit) {
        return List.of();
    }

    default Set<String> quietTokens(Collection<String> ipTokens, int most) {
        return Set.of();
    }

    default Set<UUID> accountsOnTokens(Collection<String> ipTokens, int limit) {
        return Set.of();
    }

    record UsedAddress(String token, @Nullable String address) {

        public UsedAddress {
            Objects.requireNonNull(token, "token");
        }
    }
}
