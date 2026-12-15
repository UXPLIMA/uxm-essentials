package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultError;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import org.jspecify.annotations.Nullable;

public final class SetVaultIcon {

    private final VaultRepository repository;
    private final VaultNotifier notifier;

    public SetVaultIcon(VaultRepository repository, VaultNotifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, VaultError> setIcon(PlayerRef owner, int index, @Nullable String materialName) {
        Objects.requireNonNull(owner, "owner");
        VaultId id = VaultId.of(owner, index);
        Vault vault = repository.find(id).orElse(null);
        if (vault == null || !repository.update(vault.iconSet(materialName), VaultRepository.Columns.PRESENTATION)) {
            notifier.renameUnknown(owner, index);
            return Result.err(VaultError.VAULT_UNKNOWN);
        }
        if (materialName != null) {
            notifier.iconSet(owner, index, materialName);
        }
        return Result.ok();
    }
}
