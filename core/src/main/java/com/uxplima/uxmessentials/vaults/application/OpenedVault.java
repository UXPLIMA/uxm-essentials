package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;

import com.uxplima.uxmessentials.vaults.domain.Vault;

public record OpenedVault(Vault vault, VaultOpenFee fee) {

    public OpenedVault {
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(fee, "fee");
    }
}
