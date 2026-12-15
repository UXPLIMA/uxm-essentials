package com.uxplima.uxmessentials.vaults.adapter;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Sound;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.vaults.CachedVaultRepository;
import com.uxplima.uxmessentials.persistence.vaults.VaultRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.VaultSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.vaults.adapter.inbound.command.VaultCommands;
import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultSelectorMenu;
import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultView;
import com.uxplima.uxmessentials.vaults.adapter.inbound.listener.VaultQuitListener;
import com.uxplima.uxmessentials.vaults.adapter.inbound.listener.VaultReturnListener;
import com.uxplima.uxmessentials.vaults.adapter.outbound.BukkitVaultItemReceiver;
import com.uxplima.uxmessentials.vaults.adapter.outbound.LoggingVaultAudit;
import com.uxplima.uxmessentials.vaults.adapter.outbound.VaultCleanupSweep;
import com.uxplima.uxmessentials.vaults.application.DeleteVault;
import com.uxplima.uxmessentials.vaults.application.ListVaults;
import com.uxplima.uxmessentials.vaults.application.OpenAdminVault;
import com.uxplima.uxmessentials.vaults.application.OpenVault;
import com.uxplima.uxmessentials.vaults.application.PurgeInactiveVaults;
import com.uxplima.uxmessentials.vaults.application.RenameVault;
import com.uxplima.uxmessentials.vaults.application.ReturnVaultItems;
import com.uxplima.uxmessentials.vaults.application.SaveVault;
import com.uxplima.uxmessentials.vaults.application.SetVaultIcon;
import com.uxplima.uxmessentials.vaults.application.VaultAmountQuota;
import com.uxplima.uxmessentials.vaults.application.VaultCharge;
import com.uxplima.uxmessentials.vaults.application.VaultChargeSettings;
import com.uxplima.uxmessentials.vaults.application.VaultNotifier;
import com.uxplima.uxmessentials.vaults.application.VaultSizeQuota;
import com.uxplima.uxmessentials.vaults.application.VaultWindows;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import com.uxplima.uxmessentials.vaults.application.port.VaultEconomy;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmlib.gui.StorageGui;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VaultsWiring {

    private VaultsWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            AuditChannel auditChannel,
            Persistence persistence,
            Bus bus,
            Menus menus,
            MenuBindings menuBindings) {
        return wire(plugin, ctx, auditChannel, persistence, bus, Optional.empty(), menus, menuBindings);
    }

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            AuditChannel auditChannel,
            Persistence persistence,
            Bus bus,
            Optional<VaultEconomy> vaultEconomy,
            Menus menus,
            MenuBindings menuBindings) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(vaultEconomy, "vaultEconomy");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        Clock clock = Clock.systemUTC();
        VaultSettings settings = new VaultSettings(ctx.config());
        CachedVaultRepository cached = VaultRepositories.cachedConcrete(persistence);
        bus.registry().registerPlayerCacheDrop(cached::invalidateAll);
        VaultRepository repository = VaultSync.repository(cached, bus.publisher());
        VaultAudit audit = new LoggingVaultAudit(auditChannel.logger());
        VaultAmountQuota amountQuota = new VaultAmountQuota(kernel.permissions(), settings.defaultAmount());
        VaultSizeQuota sizeQuota = new VaultSizeQuota(kernel.permissions(), settings.defaultSize());
        ReturnVaultItems returns = new ReturnVaultItems(
                kernel.scheduler(),
                VaultRepositories.itemReturns(persistence, clock),
                new BukkitVaultItemReceiver(),
                new VaultNotifier(kernel.messages(), kernel.messageSink()),
                kernel.log(),
                plugin::isEnabled);
        VaultWindows<StorageGui> windows = new VaultWindows<>(
                new SaveVault(repository, kernel.events()),
                repository,
                returns,
                kernel.scheduler(),
                plugin::isEnabled,
                clock,
                kernel.log());
        bus.registry().register(VaultSync.listener(cached, windows::forget));
        VaultServices services = assemble(
                plugin,
                kernel,
                settings,
                repository,
                clock,
                vaultEconomy,
                audit,
                amountQuota,
                sizeQuota,
                windows,
                menus,
                menuBindings);
        AtomicBoolean running = new AtomicBoolean(true);
        Optional<VaultCleanupSweep> sweep = cleanupSweep(kernel, settings, repository, audit, running, clock);
        return new Wired(
                VaultCommands.all(services),
                List.of(new VaultReturnListener(returns, kernel.scheduler()), new VaultQuitListener(services.view())),
                services.view(),
                services.selector(),
                repository,
                amountQuota,
                sizeQuota,
                services,
                sweep,
                running);
    }

    private static Optional<VaultCleanupSweep> cleanupSweep(
            KernelPorts kernel,
            VaultSettings settings,
            VaultRepository repository,
            VaultAudit audit,
            AtomicBoolean running,
            Clock clock) {
        if (!settings.cleanupEnabled()) {
            return Optional.empty();
        }
        return Optional.of(new VaultCleanupSweep(
                kernel.scheduler(),
                new PurgeInactiveVaults(repository),
                audit,
                settings.cleanupInterval(),
                settings.cleanupInactive(),
                running::get,
                kernel.log(),
                clock));
    }

    private static VaultServices assemble(
            Plugin plugin,
            KernelPorts kernel,
            VaultSettings settings,
            VaultRepository repository,
            Clock clock,
            Optional<VaultEconomy> vaultEconomy,
            VaultAudit audit,
            VaultAmountQuota amountQuota,
            VaultSizeQuota sizeQuota,
            VaultWindows<StorageGui> windows,
            Menus menus,
            MenuBindings menuBindings) {
        VaultNotifier notifier = new VaultNotifier(kernel.messages(), kernel.messageSink());
        VaultCharge charge = buildCharge(kernel, settings, vaultEconomy);
        SaveVault saveVault = new SaveVault(repository, kernel.events());
        @Nullable Sound openSound = BukkitRegistryKeys.resolveSound(settings.openSound());
        VaultView view = new VaultView(
                kernel.messages(),
                kernel.messageSink(),
                windows,
                kernel.scheduler(),
                kernel.permissions(),
                settings.itemPolicy(),
                openSound,
                plugin::isEnabled,
                kernel.log());
        OpenVault openVault = new OpenVault(repository, amountQuota, sizeQuota, charge, clock);
        ListVaults listVaults = new ListVaults(repository);
        VaultSelectorMenu selector = new VaultSelectorMenu(
                menus,
                kernel.messages(),
                kernel.messageSink(),
                kernel.scheduler(),
                listVaults,
                amountQuota,
                openVault,
                view,
                notifier,
                settings.chargeSettings(),
                settings.selectorSettings());
        selector.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        return new VaultServices(
                openVault,
                listVaults,
                new OpenAdminVault(repository, sizeQuota, audit, clock),
                new DeleteVault(repository, charge, audit, notifier),
                new RenameVault(repository, notifier),
                new SetVaultIcon(repository, notifier),
                saveVault,
                amountQuota,
                sizeQuota,
                notifier,
                view,
                selector,
                settings.selectorEnabled(),
                settings.maxNameLength(),
                settings.allowCustomIcon(),
                settings.chargeSettings(),
                kernel);
    }

    private static VaultCharge buildCharge(
            KernelPorts kernel, VaultSettings settings, Optional<VaultEconomy> vaultEconomy) {
        if (!settings.economyEnabled() || vaultEconomy.isEmpty()) {
            return new VaultCharge(kernel.permissions(), Optional.empty(), VaultChargeSettings.allFree());
        }
        return new VaultCharge(kernel.permissions(), vaultEconomy, settings.chargeSettings());
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            VaultView view,
            VaultSelectorMenu selector,
            VaultRepository repository,
            VaultAmountQuota amountQuota,
            VaultSizeQuota sizeQuota,
            VaultServices services,
            Optional<VaultCleanupSweep> cleanupSweep,
            AtomicBoolean running) {

        private static final Duration STOP_WAIT = Duration.ofSeconds(10);

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(view, "view");
            Objects.requireNonNull(selector, "selector");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(amountQuota, "amountQuota");
            Objects.requireNonNull(sizeQuota, "sizeQuota");
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(cleanupSweep, "cleanupSweep");
            Objects.requireNonNull(running, "running");
        }

        public void startBackgroundWork() {
            cleanupSweep.ifPresent(VaultCleanupSweep::start);
        }

        public void stop() {
            running.set(false);
            view.stop(STOP_WAIT);
        }
    }
}
