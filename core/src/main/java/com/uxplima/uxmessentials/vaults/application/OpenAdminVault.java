package com.uxplima.uxmessentials.vaults.application;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;

public final class OpenAdminVault {

    private final VaultRepository repository;
    private final VaultSizeQuota sizeQuota;
    private final VaultAudit audit;
    private final Clock clock;

    public OpenAdminVault(VaultRepository repository, VaultSizeQuota sizeQuota, VaultAudit audit, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sizeQuota = Objects.requireNonNull(sizeQuota, "sizeQuota");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Vault open(PlayerRef actor, PlayerRef owner, int index) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(owner, "owner");
        VaultId id = VaultId.of(owner, index);
        VaultSize size = sizeQuota.resolve(owner);
        Optional<Vault> stored = repository.find(id);
        Vault vault = stored.map(existing -> existing.openedAt(atLeast(size, existing.size())))
                .orElseGet(() -> Vault.allocate(id, size, clock.instant()));
        audit.adminOpened(actor, owner, owner.uuid(), index);
        return vault;
    }

    private static VaultSize atLeast(VaultSize resolved, VaultSize stored) {
        return stored.rows() > resolved.rows() ? stored : resolved;
    }
}
