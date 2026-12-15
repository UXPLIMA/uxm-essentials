package com.uxplima.uxmessentials.economy.application.port;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface EconomyMaintenance {

    int countTransactionsBefore(long cutoffMillis);

    int deleteTransactionsBefore(long cutoffMillis);

    List<PlayerRef> allOwners();

    Set<UUID> protectedOwners();

    int purgeOwners(Collection<UUID> owners);
}
