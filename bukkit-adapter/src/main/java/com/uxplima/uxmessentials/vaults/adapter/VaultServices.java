package com.uxplima.uxmessentials.vaults.adapter;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultSelectorMenu;
import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultView;
import com.uxplima.uxmessentials.vaults.application.DeleteVault;
import com.uxplima.uxmessentials.vaults.application.ListVaults;
import com.uxplima.uxmessentials.vaults.application.OpenAdminVault;
import com.uxplima.uxmessentials.vaults.application.OpenVault;
import com.uxplima.uxmessentials.vaults.application.RenameVault;
import com.uxplima.uxmessentials.vaults.application.SaveVault;
import com.uxplima.uxmessentials.vaults.application.SetVaultIcon;
import com.uxplima.uxmessentials.vaults.application.VaultAmountQuota;
import com.uxplima.uxmessentials.vaults.application.VaultChargeSettings;
import com.uxplima.uxmessentials.vaults.application.VaultNotifier;
import com.uxplima.uxmessentials.vaults.application.VaultSizeQuota;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record VaultServices(
        OpenVault openVault,
        ListVaults listVaults,
        OpenAdminVault openAdminVault,
        DeleteVault deleteVault,
        RenameVault renameVault,
        SetVaultIcon setVaultIcon,
        SaveVault saveVault,
        VaultAmountQuota amountQuota,
        VaultSizeQuota sizeQuota,
        VaultNotifier notifier,
        VaultView view,
        VaultSelectorMenu selector,
        boolean selectorEnabled,
        int maxNameLength,
        boolean allowCustomIcon,
        VaultChargeSettings chargeSettings,
        KernelPorts kernel) {

    public VaultServices {
        Objects.requireNonNull(openVault, "openVault");
        Objects.requireNonNull(listVaults, "listVaults");
        Objects.requireNonNull(openAdminVault, "openAdminVault");
        Objects.requireNonNull(deleteVault, "deleteVault");
        Objects.requireNonNull(renameVault, "renameVault");
        Objects.requireNonNull(setVaultIcon, "setVaultIcon");
        Objects.requireNonNull(saveVault, "saveVault");
        Objects.requireNonNull(amountQuota, "amountQuota");
        Objects.requireNonNull(sizeQuota, "sizeQuota");
        Objects.requireNonNull(notifier, "notifier");
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(selector, "selector");
        Objects.requireNonNull(chargeSettings, "chargeSettings");
        Objects.requireNonNull(kernel, "kernel");
    }
}
