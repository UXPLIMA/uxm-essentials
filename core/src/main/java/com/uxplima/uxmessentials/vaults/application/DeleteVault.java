package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultError;
import com.uxplima.uxmessentials.vaults.domain.VaultId;

public final class DeleteVault {

    private final VaultRepository repository;
    private final VaultCharge charge;
    private final VaultAudit audit;
    private final VaultNotifier notifier;

    public DeleteVault(VaultRepository repository, VaultCharge charge, VaultAudit audit, VaultNotifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.charge = Objects.requireNonNull(charge, "charge");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, VaultError> delete(PlayerRef owner, int index) {
        Objects.requireNonNull(owner, "owner");
        VaultId id = VaultId.of(owner, index);
        Optional<Vault> found = repository.find(id);
        if (found.isEmpty() || !repository.delete(id, found.get().paid())) {
            notifier.deleteUnknown(owner, index);
            return Result.err(VaultError.DELETE_UNKNOWN);
        }
        charge.refund(owner, found.get().paid());
        notifier.deleted(owner, index);
        return Result.ok();
    }

    public Result<Unit, VaultError> deleteOther(PlayerRef actor, PlayerRef owner, int index) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(owner, "owner");
        VaultId id = VaultId.of(owner, index);
        Optional<Vault> found = repository.find(id);
        if (found.isEmpty() || !repository.delete(id, found.get().paid())) {
            notifier.deleteUnknown(actor, index);
            return Result.err(VaultError.DELETE_UNKNOWN);
        }
        audit.adminDeleted(actor, owner, owner.uuid(), index);
        notifier.deleted(actor, index);
        return Result.ok();
    }
}
