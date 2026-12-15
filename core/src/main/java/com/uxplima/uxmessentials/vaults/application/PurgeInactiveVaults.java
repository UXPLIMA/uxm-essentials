package com.uxplima.uxmessentials.vaults.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;

public final class PurgeInactiveVaults {

    private final VaultRepository repository;

    public PurgeInactiveVaults(VaultRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public int purge(Duration inactiveFor, Instant now) {
        Objects.requireNonNull(inactiveFor, "inactiveFor");
        Objects.requireNonNull(now, "now");
        if (inactiveFor.isNegative()) {
            throw new IllegalArgumentException("inactiveFor must not be negative: " + inactiveFor);
        }
        return repository.deleteUntouchedBefore(now.minus(inactiveFor));
    }
}
