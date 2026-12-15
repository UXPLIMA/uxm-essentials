package com.uxplima.uxmessentials.vaults.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.VaultError;

public final class ListVaults {

    private final VaultRepository repository;

    public ListVaults(VaultRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Result<List<VaultSummary>, VaultError> list(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        List<VaultSummary> summaries = repository.summaries(owner);
        return summaries.isEmpty() ? Result.err(VaultError.NONE_OWNED) : Result.ok(summaries);
    }
}
