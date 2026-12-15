package com.uxplima.uxmessentials.economy.adapter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.economy.adapter.inbound.command.EconomyCommands;
import com.uxplima.uxmessentials.economy.adapter.inbound.gui.BaltopMenu;
import com.uxplima.uxmessentials.economy.adapter.inbound.gui.PayConfirmPanelMenu;
import com.uxplima.uxmessentials.economy.adapter.inbound.gui.TransactionsHistoryMenu;
import com.uxplima.uxmessentials.economy.adapter.inbound.gui.WalletPanelMenu;
import com.uxplima.uxmessentials.economy.adapter.inbound.listener.BanknoteListener;
import com.uxplima.uxmessentials.economy.adapter.inbound.listener.CommandCostListener;
import com.uxplima.uxmessentials.economy.adapter.inbound.listener.ItemReturnListener;
import com.uxplima.uxmessentials.economy.adapter.outbound.BaltopSnapshots;
import com.uxplima.uxmessentials.economy.adapter.outbound.BukkitInventoryCalculations;
import com.uxplima.uxmessentials.economy.adapter.outbound.BukkitSellerInventory;
import com.uxplima.uxmessentials.economy.adapter.outbound.EconomyProviderRegistrar;
import com.uxplima.uxmessentials.economy.adapter.outbound.LoanRepaymentTask;
import com.uxplima.uxmessentials.economy.adapter.outbound.LoggingEconomyAudit;
import com.uxplima.uxmessentials.economy.adapter.outbound.PermissionBaltopExemption;
import com.uxplima.uxmessentials.economy.adapter.outbound.PermissionTaxExemption;
import com.uxplima.uxmessentials.economy.adapter.outbound.PhysicalWalletRepositoryDecorator;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderKitEconomy;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderNpcEconomy;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderTaxSink;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderWarpEconomy;
import com.uxplima.uxmessentials.economy.adapter.outbound.SalaryTask;
import com.uxplima.uxmessentials.economy.adapter.outbound.SchedulerPendingPayRegistry;
import com.uxplima.uxmessentials.economy.adapter.outbound.ShopWorthSource;
import com.uxplima.uxmessentials.economy.adapter.outbound.SnapshotBaltopProvider;
import com.uxplima.uxmessentials.economy.adapter.outbound.backend.CurrencyBackends;
import com.uxplima.uxmessentials.economy.application.AmountFormat;
import com.uxplima.uxmessentials.economy.application.BalTop;
import com.uxplima.uxmessentials.economy.application.Balance;
import com.uxplima.uxmessentials.economy.application.CombiningWorthSource;
import com.uxplima.uxmessentials.economy.application.EcoAdmin;
import com.uxplima.uxmessentials.economy.application.EconomyNotifier;
import com.uxplima.uxmessentials.economy.application.ExchangeService;
import com.uxplima.uxmessentials.economy.application.LookupWorth;
import com.uxplima.uxmessentials.economy.application.NativeCurrencyBackend;
import com.uxplima.uxmessentials.economy.application.Pay;
import com.uxplima.uxmessentials.economy.application.PayAll;
import com.uxplima.uxmessentials.economy.application.PayTaxation;
import com.uxplima.uxmessentials.economy.application.PayToggle;
import com.uxplima.uxmessentials.economy.application.PublishingEconomyProvider;
import com.uxplima.uxmessentials.economy.application.ReturnUnsoldItems;
import com.uxplima.uxmessentials.economy.application.RoutingEconomyProvider;
import com.uxplima.uxmessentials.economy.application.SellAll;
import com.uxplima.uxmessentials.economy.application.SellItem;
import com.uxplima.uxmessentials.economy.application.SetWorth;
import com.uxplima.uxmessentials.economy.application.WorthSource;
import com.uxplima.uxmessentials.economy.application.WorthTable;
import com.uxplima.uxmessentials.economy.application.port.AccountSweep;
import com.uxplima.uxmessentials.economy.application.port.BaltopExemption;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.application.port.EconomyAudit;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.PayPreferences;
import com.uxplima.uxmessentials.economy.application.port.PendingPayRegistry;
import com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.application.port.WorthOverrideStore;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.homes.adapter.outbound.ProviderHomeEconomy;
import com.uxplima.uxmessentials.homes.application.port.HomeEconomy;
import com.uxplima.uxmessentials.kits.application.port.KitEconomy;
import com.uxplima.uxmessentials.persistence.economy.CachedWalletRepository;
import com.uxplima.uxmessentials.persistence.economy.WalletLedger;
import com.uxplima.uxmessentials.persistence.economy.WalletRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.WalletSync;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerNotices;
import com.uxplima.uxmessentials.vaults.adapter.outbound.ProviderVaultEconomy;
import com.uxplima.uxmessentials.vaults.application.port.VaultEconomy;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmlib.config.DataFiles;
import com.uxplima.uxmlib.hook.Integrations;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyWiring {

    private EconomyWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel auditChannel,
            Persistence persistence,
            Bus bus,
            Integrations hooks,
            com.uxplima.uxmlib.gui.input.@org.jspecify.annotations.Nullable TextInput textInput,
            com.uxplima.uxmessentials.shared.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerPickerView
                    picker,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Optional<com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger> dailyRewards,
            PlayerNotices notices) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(notices, "notices");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(auditChannel, "auditChannel");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(hooks, "hooks");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(dailyRewards, "dailyRewards");
        KernelPorts kernel = ctx.kernel();
        EconomyConfig settings = new EconomyConfig(ctx.config());
        CurrencyRegistry currencies = settings.currencies();
        Clock clock = Clock.systemUTC();

        CachedWalletRepository cached = WalletRepositories.cachedConcrete(persistence, currencies, clock);
        bus.registry().register(WalletSync.listener(cached));
        bus.registry().registerPlayerCacheDrop(cached::invalidateAll);

        WalletRepository repository = WalletSync.repository(cached, bus.publisher());

        WalletLedger ledger = WalletRepositories.ledgerOver(
                repository,
                persistence,
                kernel.scheduler(),
                kernel.log(),
                settings.writeDebounce(),
                settings.batchFlush());

        PendingTransactionRepository pendingRepo = WalletRepositories.pendingTransactionRepository(persistence);
        BukkitInventoryCalculations calculations = new BukkitInventoryCalculations();
        WalletRepository decoratedRepository = new PhysicalWalletRepositoryDecorator(
                ledger.repository(),
                pendingRepo,
                calculations,
                currencies,
                kernel.scheduler(),
                kernel.playerLookup(),
                kernel.log());

        ResolvedEconomy resolved =
                resolveProvider(plugin, ctx, kernel, hooks, settings, currencies, decoratedRepository, clock);
        AccountSweep journal = WalletSync.sweep(
                WalletRepositories.accountSweep(persistence, ledger.telemetry(), currencies, clock, kernel.log()),
                cached,
                bus.publisher());
        java.util.function.Function<Currency, Optional<com.uxplima.uxmessentials.economy.application.port.ItemPurse>>
                purses = deferredPurses(
                        resolved,
                        new com.uxplima.uxmessentials.economy.adapter.outbound.BukkitItemPurse(
                                kernel.scheduler(), calculations, kernel.log()));
        EconomyNotifier deliveryNotifier =
                new EconomyNotifier(kernel.messages(), kernel.messageSink(), settings.amountFormat());
        java.util.concurrent.atomic.AtomicReference<com.uxplima.uxmessentials.economy.application.DeliverPendingCredits>
                creditsAfterReset = new java.util.concurrent.atomic.AtomicReference<>();
        com.uxplima.uxmessentials.economy.application.DeliverSweptItems sweptItems =
                new com.uxplima.uxmessentials.economy.application.DeliverSweptItems(
                        WalletRepositories.itemDeliveries(persistence, clock),
                        purses,
                        currencies,
                        ledger.telemetry(),
                        deliveryNotifier,
                        kernel.events(),
                        player -> {
                            com.uxplima.uxmessentials.economy.application.DeliverPendingCredits credits =
                                    creditsAfterReset.get();
                            if (credits != null) {
                                credits.deliver(player);
                            }
                        },
                        kernel.playerLookup(),
                        kernel.scheduler(),
                        kernel.log(),
                        clock);
        com.uxplima.uxmessentials.economy.application.DeliverPendingCredits pendingCredits =
                new com.uxplima.uxmessentials.economy.application.DeliverPendingCredits(
                        resolved.provider(),
                        pendingRepo,
                        deliveryNotifier,
                        kernel.playerLookup(),
                        kernel.log(),
                        sweptItems::heldCurrencies);
        creditsAfterReset.set(pendingCredits);
        Runnable handOver = new com.uxplima.uxmessentials.economy.adapter.outbound.OnlineItemHandover(
                kernel.scheduler(), sweptItems, kernel.log());
        bus.registry().register(message -> {
            if (message instanceof com.uxplima.uxmessentials.shared.network.AllBalancesChanged) {
                handOver.run();
            }
        });
        SweepParts sweep = new SweepParts(
                journal,
                sweepModes(resolved.ledgerInPlay(), purses),
                sweepLanes(resolved.vaultForeign(), kernel.scheduler()),
                sweptItems,
                pendingCredits,
                handOver,
                new com.uxplima.uxmessentials.shared.adapter.outbound.lookup.ServerKnownPlayers(
                        plugin.getServer(),
                        kernel.scheduler(),
                        new com.uxplima.uxmessentials.persistence.lookup.JooqPlayerNameRepository(persistence.dsl()),
                        kernel.log())::recordAll);
        return assemble(
                plugin,
                ctx,
                auditChannel,
                persistence,
                settings,
                currencies,
                ledger,
                cached,
                resolved.provider(),
                resolved.backends(),
                decoratedRepository,
                sweep,
                textInput,
                picker,
                menus,
                menuBindings,
                dataFolder,
                dailyRewards.map(stamps -> new com.uxplima.uxmessentials.economy.application.ClaimDailyReward(
                        stamps, clock, settings.dailyRewardCooldown())),
                notices);
    }

    private static ResolvedEconomy resolveProvider(
            Plugin plugin,
            ModuleContext ctx,
            KernelPorts kernel,
            Integrations hooks,
            EconomyConfig settings,
            CurrencyRegistry currencies,
            WalletRepository repository,
            Clock clock) {
        CurrencyBackendRegistry backends = CurrencyBackends.discover(
                plugin.getServer(), hooks, kernel.log(), kernel.scheduler(), repository, ctx.config());
        EconomyProvider nativeProvider = new PublishingEconomyProvider(
                new RoutingEconomyProvider(backends, currencies, clock, kernel.log()),
                kernel.events(),
                clock,
                kernel.log());
        Optional<EconomyProvider> foreign = ForeignEconomyProviders.discover(plugin, currencies, kernel.log());
        if (foreign.isPresent()) {
            kernel.log().info("event=economy_provider_deferred (consuming foreign economy)");
            return new ResolvedEconomy(
                    new PublishingEconomyProvider(foreign.get(), kernel.events(), clock, kernel.log()),
                    backends,
                    false,
                    foreign.get() instanceof com.uxplima.uxmessentials.economy.adapter.vault.VaultEconomyAdapter);
        }
        logBackendsInUse(currencies, kernel.log());
        if (!settings.registerProvider()) {
            kernel.log().info("native economy provider registration disabled by config; using it locally");
            return new ResolvedEconomy(nativeProvider, backends, true, false);
        }
        EconomyProviderRegistrar registrar = new EconomyProviderRegistrar(
                plugin.getServer().getServicesManager(), plugin, kernel.log(), settings.registerPriority());
        EconomyProvider resolved = registrar.registerOrDefer(nativeProvider);
        if (resolved == nativeProvider) {
            ForeignEconomyProviders.publishNative(
                    plugin, resolved, currencies, settings.registerPriority(), kernel.playerLookup(), kernel.log());
        }
        return new ResolvedEconomy(resolved, backends, resolved == nativeProvider, false);
    }

    private static void logBackendsInUse(CurrencyRegistry currencies, Logger log) {
        List<Currency> foreign = currencies.all().stream()
                .filter(currency -> !"native".equals(currency.backendId()))
                .sorted(Comparator.comparing(currency -> currency.id().value()))
                .toList();
        if (foreign.isEmpty()) {
            log.info(
                    "event=currency_backends_in_use backends=native currencies={}",
                    currencies.all().size());
            return;
        }
        foreign.forEach(currency -> log.info(
                "event=currency_backend_in_use currency={} backend={}",
                currency.id().value(),
                currency.backendId()));
    }

    private record ResolvedEconomy(
            EconomyProvider provider, CurrencyBackendRegistry backends, boolean ledgerInPlay, boolean vaultForeign) {}

    private record SweepParts(
            AccountSweep journal,
            java.util.function.Function<Currency, com.uxplima.uxmessentials.economy.domain.SweepMode> modes,
            java.util.function.Function<Currency, com.uxplima.uxmessentials.economy.application.port.ProviderLane>
                    lanes,
            com.uxplima.uxmessentials.economy.application.DeliverSweptItems items,
            com.uxplima.uxmessentials.economy.application.DeliverPendingCredits credits,
            Runnable handOver,
            com.uxplima.uxmessentials.economy.application.port.KnownPlayers knownPlayers) {}

    private static java.util.function.Function<
                    Currency, Optional<com.uxplima.uxmessentials.economy.application.port.ItemPurse>>
            deferredPurses(
                    ResolvedEconomy resolved, com.uxplima.uxmessentials.economy.application.port.ItemPurse items) {
        return currency -> {
            if (currency.isPhysical()) {
                return Optional.of(items);
            }
            if (!resolved.ledgerInPlay()) {
                return Optional.empty();
            }
            return resolved.backends()
                    .find(currency.backendId())
                    .filter(backend -> !backend.worksOffline())
                    .map(com.uxplima.uxmessentials.economy.application.BackendPurse::new);
        };
    }

    private static java.util.function.Function<Currency, com.uxplima.uxmessentials.economy.domain.SweepMode> sweepModes(
            boolean ledgerInPlay,
            java.util.function.Function<
                            Currency, Optional<com.uxplima.uxmessentials.economy.application.port.ItemPurse>>
                    purses) {
        return currency -> {
            if (purses.apply(currency).isPresent()) {
                return com.uxplima.uxmessentials.economy.domain.SweepMode.DEFERRED;
            }
            boolean onLedger = ledgerInPlay && NativeCurrencyBackend.ID.equals(currency.backendId());
            return onLedger
                    ? com.uxplima.uxmessentials.economy.domain.SweepMode.LEDGER
                    : com.uxplima.uxmessentials.economy.domain.SweepMode.PROVIDER;
        };
    }

    private static java.util.function.Function<
                    Currency, com.uxplima.uxmessentials.economy.application.port.ProviderLane>
            sweepLanes(boolean vaultForeign, com.uxplima.uxmessentials.shared.application.port.Scheduler scheduler) {
        com.uxplima.uxmessentials.economy.application.port.ProviderLane global =
                new com.uxplima.uxmessentials.economy.adapter.outbound.GlobalRegionLane(scheduler);
        com.uxplima.uxmessentials.economy.application.port.ProviderLane inPlace =
                com.uxplima.uxmessentials.economy.application.port.ProviderLane.inPlace();
        return currency -> vaultForeign || "vault".equals(currency.backendId()) ? global : inPlace;
    }

    private static Wired assemble(
            Plugin plugin,
            ModuleContext ctx,
            com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel auditChannel,
            Persistence persistence,
            EconomyConfig settings,
            CurrencyRegistry currencies,
            WalletLedger ledger,
            CachedWalletRepository cached,
            EconomyProvider resolved,
            CurrencyBackendRegistry backends,
            WalletRepository repository,
            SweepParts sweep,
            com.uxplima.uxmlib.gui.input.@org.jspecify.annotations.Nullable TextInput textInput,
            com.uxplima.uxmessentials.shared.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerPickerView
                    picker,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            Optional<com.uxplima.uxmessentials.economy.application.ClaimDailyReward> networkDailyReward,
            PlayerNotices notices) {
        KernelPorts kernel = ctx.kernel();
        BaltopExemption exemption = new PermissionBaltopExemption(kernel.permissions(), settings.baltopExemptNode());
        BaltopSnapshots snapshots = new BaltopSnapshots(
                resolved,
                exemption,
                kernel.scheduler(),
                settings.baltopCacheTtl(),
                settings.baltopCapacity(),
                settings.baltopExcludeBanned(),
                settings.baltopMinBalance(),
                new com.uxplima.uxmessentials.economy.adapter.outbound.BukkitBannedLookup());
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.CurrencyPickerMenu currencyPicker =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.CurrencyPickerMenu(
                        menus, kernel.messages(), kernel.scheduler());
        currencyPicker.register(menuBindings, dataFolder, kernel.log());
        EconomyServices services = useCases(
                plugin,
                auditChannel,
                persistence,
                kernel,
                settings,
                currencies,
                repository,
                sweep,
                resolved,
                snapshots,
                ledger.telemetry(),
                textInput,
                currencyPicker,
                menus,
                menuBindings,
                dataFolder,
                notices);
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.EconomyAdminGuiViews adminGui = null;
        if (textInput != null && picker != null) {
            com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText guiText =
                    new com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText(kernel.messages());
            adminGui = com.uxplima.uxmessentials.economy.adapter.inbound.gui.EconomyAdminGuiViews.create(
                    menus,
                    menuBindings,
                    dataFolder,
                    kernel.log(),
                    guiText,
                    kernel.messages(),
                    kernel.scheduler(),
                    picker,
                    currencyPicker,
                    textInput,
                    kernel.playerLookup(),
                    resolved,
                    services.ecoAdmin(),
                    currencies,
                    services.notifier(),
                    services.historyView());
        }
        List<CommandRegistration> commands =
                EconomyCommands.all(plugin, settings, services, kernel.messages(), adminGui);
        Optional<com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts> receipts =
                Optional.of(new com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts(
                        kernel.messages(), kernel.messageSink()));
        WarpEconomy warpEconomy = new ProviderWarpEconomy(resolved, currencies.defaultCurrency(), receipts);
        KitEconomy kitEconomy = new ProviderKitEconomy(resolved, currencies.defaultCurrency(), receipts);
        HomeEconomy homeEconomy = new ProviderHomeEconomy(resolved, currencies.defaultCurrency(), receipts);
        VaultEconomy vaultEconomy = new ProviderVaultEconomy(resolved, currencies.defaultCurrency(), receipts);
        ClickActionEconomy npcEconomy = new ProviderNpcEconomy(resolved, currencies.defaultCurrency(), receipts);

        java.util.List<org.bukkit.event.Listener> listenersList = new java.util.ArrayList<>();
        listenersList.add(new com.uxplima.uxmessentials.economy.adapter.inbound.listener.PendingTransactionListener(
                sweep.credits(), sweep.items(), kernel.scheduler()));
        listenersList.add(new ItemReturnListener(services.returnUnsoldItems(), kernel.scheduler()));

        if (settings.commandCostsEnabled()) {
            listenersList.add(new CommandCostListener(
                    resolved, settings.commandCosts(), currencies.defaultCurrency(), services.notifier()));
        }
        if (settings.banknotesEnabled()) {
            listenersList.add(new BanknoteListener(services.banknoteRedeemer()));
        }
        if (settings.dailyRewardEnabled()) {
            listenersList.add(new com.uxplima.uxmessentials.economy.adapter.inbound.listener.DailyRewardListener(
                    plugin,
                    resolved,
                    services.notifier(),
                    kernel.scheduler(),
                    settings.dailyRewardCurrency(currencies),
                    true,
                    settings.dailyRewardAmount(),
                    settings.dailyRewardCooldown(),
                    networkDailyReward));
        }
        List<org.bukkit.event.Listener> listeners = List.copyOf(listenersList);

        com.uxplima.uxmessentials.economy.adapter.outbound.SalaryTask salaryTask =
                new com.uxplima.uxmessentials.economy.adapter.outbound.SalaryTask(
                        plugin,
                        kernel.scheduler(),
                        resolved,
                        kernel.permissions(),
                        services.notifier(),
                        currencies.defaultCurrency(),
                        settings.salaryEnabled(),
                        settings.salaryInterval(),
                        settings.salaryDefaultAmount());

        com.uxplima.uxmessentials.economy.adapter.outbound.LoanRepaymentTask loanRepaymentTask =
                new com.uxplima.uxmessentials.economy.adapter.outbound.LoanRepaymentTask(
                        kernel.scheduler(),
                        services.loanService(),
                        kernel.log(),
                        settings.loansEnabled(),
                        settings.loanSweepInterval());

        com.uxplima.uxmessentials.economy.adapter.outbound.EconomyMaintenanceTask maintenanceTask =
                new com.uxplima.uxmessentials.economy.adapter.outbound.EconomyMaintenanceTask(
                        WalletRepositories.maintenance(persistence),
                        kernel.scheduler(),
                        kernel.log(),
                        Clock.systemUTC(),
                        new com.uxplima.uxmessentials.economy.adapter.outbound.BukkitPlayerLastSeen(
                                kernel.playerLookup()),
                        settings.maintenanceEnabled(),
                        settings.maintenanceInterval(),
                        settings.maintenancePurgeInactiveDays(),
                        settings.maintenancePruneTransactionDays(),
                        settings.maintenanceDryRun());

        com.uxplima.uxmessentials.economy.adapter.outbound.BankInterestTask bankInterestTask =
                new com.uxplima.uxmessentials.economy.adapter.outbound.BankInterestTask(
                        com.uxplima.uxmessentials.persistence.economy.WalletRepositories.bankRepository(
                                persistence, currencies, Clock.systemUTC()),
                        settings.bankInterestPolicy(),
                        kernel.scheduler(),
                        kernel.log());

        return new Wired(
                commands,
                listeners,
                warpEconomy,
                kitEconomy,
                homeEconomy,
                vaultEconomy,
                npcEconomy,
                ledger,
                snapshots,
                resolved,
                backends,
                currencies,
                plugin,
                settings.registerProvider(),
                currencies.defaultCurrency(),
                settings.amountFormat(),
                salaryTask,
                loanRepaymentTask,
                maintenanceTask,
                bankInterestTask,
                services.walletView(),
                services.ecoAdmin(),
                services.returnUnsoldItems(),
                settings.allowNonAtomicRecurring(),
                cached,
                () -> kernel.scheduler().async(services.ecoAdmin()::resumeSweeps));
    }

    private static boolean walletLedgerIsAuthoritative(
            EconomyProvider resolved, CurrencyRegistry currencies, KernelPorts kernel) {
        if (!runsOnOurLedger(resolved)) {
            return false;
        }
        List<String> foreign = foreignBackedCurrencies(currencies);
        if (foreign.isEmpty()) {
            return true;
        }
        kernel.log()
                .warn(
                        "event=wallet_ledger_not_authoritative foreign_currencies={} disabled=exchange,bank,loan",
                        foreign);
        return false;
    }

    static boolean runsOnOurLedger(EconomyProvider resolved) {
        EconomyProvider routed =
                resolved instanceof PublishingEconomyProvider publishing ? publishing.inner() : resolved;
        return routed instanceof RoutingEconomyProvider;
    }

    private static Optional<WorthSource> shopWorthFallback(
            EconomyConfig settings, Server server, Logger log, CurrencyRegistry currencies) {
        if (!settings.shopWorthFallbackEnabled() || !ShopWorthSource.present(server)) {
            return Optional.empty();
        }
        log.info("event=worth_fallback_bound provider=economyshopgui");
        return Optional.of(new ShopWorthSource(
                server, log, currencies.defaultCurrency().id().value()));
    }

    static List<String> foreignBackedCurrencies(CurrencyRegistry currencies) {
        Objects.requireNonNull(currencies, "currencies");
        return currencies.all().stream()
                .filter(currency -> !NativeCurrencyBackend.ID.equals(currency.backendId()))
                .map(currency -> currency.id().value() + "=" + currency.backendId())
                .sorted()
                .toList();
    }

    private static EconomyServices useCases(
            Plugin plugin,
            com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel auditChannel,
            Persistence persistence,
            KernelPorts kernel,
            EconomyConfig settings,
            CurrencyRegistry currencies,
            WalletRepository repository,
            SweepParts sweep,
            EconomyProvider resolved,
            BaltopSnapshots snapshots,
            com.uxplima.uxmessentials.economy.application.port.TransactionHistory history,
            com.uxplima.uxmlib.gui.input.@org.jspecify.annotations.Nullable TextInput textInput,
            com.uxplima.uxmessentials.economy.adapter.inbound.gui.CurrencyPickerMenu currencyPicker,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            PlayerNotices notices) {
        com.uxplima.uxmlib.gui.input.TextInput input = Objects.requireNonNull(textInput, "textInput");
        EconomyNotifier notifier =
                new EconomyNotifier(kernel.messages(), kernel.messageSink(), settings.amountFormat());

        EconomyAudit baseAudit = new LoggingEconomyAudit(auditChannel.tee(kernel.log()));
        EconomyAudit audit = new com.uxplima.uxmessentials.economy.adapter.outbound.FraudDetector(
                baseAudit,
                kernel.log(),
                settings.fraudEnabled(),
                settings.fraudWebhookUrl(),
                settings.fraudSingleLimit(),
                settings.fraudVelocitySeconds(),
                settings.fraudVelocityLimit());
        audit = new com.uxplima.uxmessentials.economy.adapter.outbound.FileEconomyAudit(
                audit,
                kernel.scheduler(),
                kernel.log(),
                operationLog(plugin.getDataFolder().toPath()),
                settings.operationLogEnabled());

        PayPreferences preferences = WalletRepositories.payPreferences(persistence, settings.payToggleDefault());
        Notifier payNotifier = new Notifier(kernel.messages(), kernel.messageSink());
        PendingPayRegistry pending = new SchedulerPendingPayRegistry(
                kernel.scheduler(),
                kernel.log(),
                settings.confirmTimeout(),
                payer -> payNotifier.send(payer, EconomyMessageKey.PAY_CONFIRM_EXPIRED));
        Clock clock = Clock.systemUTC();
        EconomyProvider baltopProvider = new SnapshotBaltopProvider(resolved, snapshots);
        WorthTable configWorth = settings.worthTable(currencies, kernel.log());
        WorthOverrideStore worthOverrides = WalletRepositories.worthOverrideStore(persistence);
        WorthSource worth = shopWorthFallback(settings, plugin.getServer(), kernel.log(), currencies)
                .map(shop -> (WorthSource) new CombiningWorthSource(worthOverrides, configWorth, shop))
                .orElseGet(() -> new CombiningWorthSource(worthOverrides, configWorth));
        Currency defaultCurrency = currencies.defaultCurrency();
        PayTaxation taxation = new PayTaxation(
                settings.taxPolicy(),
                new ProviderTaxSink(resolved, settings.taxSinkAccount(), kernel.log()),
                new PermissionTaxExemption(kernel.permissions(), settings.taxBypassNode()));
        Pay pay = new Pay(resolved, preferences, pending, notifier, notices, taxation, clock);

        boolean nativeLedger = walletLedgerIsAuthoritative(resolved, currencies, kernel);
        ExchangeService exchangeService = new ExchangeService(repository, settings.exchangeRegistry(), nativeLedger);

        TransactionsHistoryMenu historyView =
                new TransactionsHistoryMenu(menus, history, kernel.scheduler(), settings.historyTimeZone());
        historyView.register(menuBindings, dataFolder, kernel.log());
        PayConfirmPanelMenu payConfirmationView = new PayConfirmPanelMenu(menus, pay, kernel.scheduler());
        payConfirmationView.register(menuBindings, dataFolder, kernel.log());
        BaltopMenu baltopGuiView = new BaltopMenu(menus, snapshots, notifier);
        baltopGuiView.register(menuBindings, dataFolder, kernel.log());
        WalletPanelMenu walletGuiView =
                new WalletPanelMenu(plugin, menus, resolved, kernel.scheduler(), notifier, historyView);
        walletGuiView.register(menuBindings, dataFolder, kernel.log());
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.EconomyExchangeMenu exchangeView =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.EconomyExchangeMenu(
                        menus,
                        resolved,
                        exchangeService,
                        kernel.scheduler(),
                        notifier,
                        kernel.messages(),
                        input,
                        currencyPicker);
        exchangeView.register(menuBindings, dataFolder, kernel.log());

        com.uxplima.uxmessentials.economy.application.port.BanknoteStore banknoteStore =
                com.uxplima.uxmessentials.persistence.economy.WalletRepositories.banknoteStore(persistence);
        com.uxplima.uxmessentials.economy.adapter.inbound.listener.BanknoteRedeemer banknoteRedeemer =
                new com.uxplima.uxmessentials.economy.adapter.inbound.listener.BanknoteRedeemer(
                        plugin, resolved, notifier, banknoteStore, kernel.log());
        com.uxplima.uxmessentials.economy.application.port.BankRepository bankRepo =
                com.uxplima.uxmessentials.persistence.economy.WalletRepositories.bankRepository(
                        persistence, currencies, clock);
        com.uxplima.uxmessentials.economy.application.port.LoanRepository loanRepo =
                com.uxplima.uxmessentials.persistence.economy.WalletRepositories.loanRepository(
                        persistence, currencies, clock);
        com.uxplima.uxmessentials.persistence.economy.EconomyBackupManager backupManager =
                com.uxplima.uxmessentials.persistence.economy.WalletRepositories.backupManager(
                        persistence, repository, currencies, plugin.getDataFolder());

        com.uxplima.uxmessentials.economy.application.BankService bankService =
                new com.uxplima.uxmessentials.economy.application.BankService(
                        bankRepo, history, kernel.events(), clock, new java.security.SecureRandom(), nativeLedger);
        com.uxplima.uxmessentials.economy.application.LoanService loanService =
                new com.uxplima.uxmessentials.economy.application.LoanService(
                        loanRepo, settings.loanPolicy(), kernel.events(), clock, nativeLedger);

        java.util.concurrent.atomic.AtomicReference<
                        com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankNavigation>
                navigationHolder = new java.util.concurrent.atomic.AtomicReference<>();
        java.util.function.Supplier<com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankNavigation> navigation =
                () -> Objects.requireNonNull(navigationHolder.get(), "bank navigation not yet wired");

        com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankListMenu bankListMenu =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankListMenu(
                        menus,
                        bankService,
                        currencies,
                        input,
                        currencyPicker,
                        kernel.scheduler(),
                        kernel.messages(),
                        navigation);
        bankListMenu.register(menuBindings, dataFolder, kernel.log());
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankMembersMenu bankMembersMenu =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankMembersMenu(
                        menus,
                        bankService,
                        input,
                        kernel.scheduler(),
                        kernel.playerLookup(),
                        kernel.messages(),
                        navigation);
        bankMembersMenu.register(menuBindings, dataFolder, kernel.log());
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankActionsMenu bankActionsView =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankActionsMenu(
                        menus, bankService, input, kernel.scheduler(), kernel.messages(), historyView, navigation);
        bankActionsView.register(menuBindings, dataFolder, kernel.log());
        navigationHolder.set(new com.uxplima.uxmessentials.economy.adapter.inbound.gui.BankNavigation(
                bankListMenu, bankActionsView, bankMembersMenu));
        com.uxplima.uxmessentials.economy.adapter.inbound.gui.LoanDashboardMenu loanGuiView =
                new com.uxplima.uxmessentials.economy.adapter.inbound.gui.LoanDashboardMenu(
                        menus,
                        loanService,
                        currencies,
                        input,
                        kernel.scheduler(),
                        kernel.messages(),
                        notifier,
                        currencyPicker);
        loanGuiView.register(menuBindings, dataFolder, kernel.log());

        return new EconomyServices(
                new Balance(resolved, notifier),
                pay,
                new PayAll(pay, notifier),
                new PayToggle(preferences, notifier),
                new BalTop(baltopProvider, notifier, settings.baltopPageSize()),
                new LookupWorth(worth, notifier, defaultCurrency, currencies.all()),
                new SellItem(resolved, worth, notifier, defaultCurrency, currencies.all(), kernel.log()),
                new SellAll(resolved, worth, notifier, defaultCurrency, currencies.all(), kernel.log()),
                new ReturnUnsoldItems(
                        kernel.scheduler(),
                        new BukkitSellerInventory(kernel.log()),
                        WalletRepositories.itemReturnStore(persistence, clock),
                        notifier,
                        kernel.log()),
                new SetWorth(worthOverrides, notifier, audit, defaultCurrency, currencies.all()),
                new EcoAdmin(
                        new com.uxplima.uxmessentials.economy.application.UncountedEconomyProvider(resolved),
                        repository,
                        audit,
                        notifier,
                        history,
                        new com.uxplima.uxmessentials.economy.application.SweepRunner(
                                sweep.journal(),
                                new com.uxplima.uxmessentials.economy.application.SweepRunner.Paths(
                                        sweep.modes(),
                                        new com.uxplima.uxmessentials.economy.application.UncountedEconomyProvider(
                                                resolved),
                                        history,
                                        sweep.lanes(),
                                        sweep.handOver(),
                                        sweep.items()::giveNow,
                                        sweep.knownPlayers()),
                                kernel.scheduler(),
                                audit,
                                notifier,
                                kernel.events(),
                                kernel.log(),
                                clock),
                        clock),
                exchangeService,
                currencies,
                snapshots,
                kernel.scheduler(),
                kernel.playerLookup(),
                notifier,
                history,
                historyView,
                payConfirmationView,
                baltopGuiView,
                walletGuiView,
                exchangeView,
                resolved,
                banknoteStore,
                banknoteRedeemer,
                bankService,
                loanService,
                backupManager,
                bankListMenu,
                loanGuiView);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<org.bukkit.event.Listener> listeners,
            WarpEconomy warpEconomy,
            KitEconomy kitEconomy,
            HomeEconomy homeEconomy,
            VaultEconomy vaultEconomy,
            ClickActionEconomy npcEconomy,
            WalletLedger ledger,
            BaltopSnapshots snapshots,
            EconomyProvider provider,
            CurrencyBackendRegistry backends,
            CurrencyRegistry currencies,
            Plugin plugin,
            boolean registered,
            Currency defaultCurrency,
            AmountFormat amountFormat,
            @org.jspecify.annotations.Nullable SalaryTask salaryTask,
            @org.jspecify.annotations.Nullable LoanRepaymentTask loanRepaymentTask,
            com.uxplima.uxmessentials.economy.adapter.outbound.EconomyMaintenanceTask maintenanceTask,
            com.uxplima.uxmessentials.economy.adapter.outbound.BankInterestTask bankInterestTask,
            WalletPanelMenu walletView,
            EcoAdmin admin,
            ReturnUnsoldItems returns,
            boolean allowNonAtomicRecurring,
            CachedWalletRepository cache,
            Runnable resumeSweeps) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(warpEconomy, "warpEconomy");
            Objects.requireNonNull(kitEconomy, "kitEconomy");
            Objects.requireNonNull(homeEconomy, "homeEconomy");
            Objects.requireNonNull(vaultEconomy, "vaultEconomy");
            Objects.requireNonNull(npcEconomy, "npcEconomy");
            Objects.requireNonNull(ledger, "ledger");
            Objects.requireNonNull(snapshots, "snapshots");
            Objects.requireNonNull(provider, "provider");
            Objects.requireNonNull(backends, "backends");
            Objects.requireNonNull(currencies, "currencies");
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(defaultCurrency, "defaultCurrency");
            Objects.requireNonNull(amountFormat, "amountFormat");
            Objects.requireNonNull(maintenanceTask, "maintenanceTask");
            Objects.requireNonNull(bankInterestTask, "bankInterestTask");
            Objects.requireNonNull(admin, "admin");
            Objects.requireNonNull(walletView, "walletView");
            Objects.requireNonNull(returns, "returns");
            Objects.requireNonNull(resumeSweeps, "resumeSweeps");
        }

        public void start() {
            ledger.start();
            snapshots.start();
            if (salaryTask != null) {
                salaryTask.start();
            }
            if (loanRepaymentTask != null) {
                loanRepaymentTask.start();
            }
            maintenanceTask.start();
            bankInterestTask.start();
            resumeSweeps.run();
        }

        public void stop() {
            returns.stop();
            bankInterestTask.stop();
            maintenanceTask.stop();
            if (loanRepaymentTask != null) {
                loanRepaymentTask.stop();
            }
            if (salaryTask != null) {
                salaryTask.stop();
            }
            snapshots.stop();
            ledger.stop();
            if (registered) {
                new EconomyProviderRegistrar(
                                plugin.getServer().getServicesManager(),
                                plugin,
                                new com.uxplima.uxmessentials.shared.adapter.outbound.log.Slf4jLogger(
                                        plugin.getSLF4JLogger()),
                                org.bukkit.plugin.ServicePriority.Normal)
                        .unregister(provider);
                ForeignEconomyProviders.withdrawNative(plugin);
            }
        }
    }

    static Path operationLog(Path folder) {
        Path now = DataFiles.resolve(folder, "logs/economy.log");
        Path old = folder.resolve("economy").resolve("operations.log");
        try {
            if (Files.isRegularFile(old) && !Files.exists(now)) {
                Files.move(old, now);
            }
        } catch (IOException unmovable) {
            throw new UncheckedIOException("cannot move " + old + " into data/logs", unmovable);
        }
        return now;
    }
}
