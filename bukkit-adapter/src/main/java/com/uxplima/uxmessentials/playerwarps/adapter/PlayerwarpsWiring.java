package com.uxplima.uxmessentials.playerwarps.adapter;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.economy.application.RecurringChargePolicy;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.persistence.messaging.MessagingStores;
import com.uxplima.uxmessentials.persistence.playerwarps.JooqPlayerWarpEconomy;
import com.uxplima.uxmessentials.persistence.playerwarps.PlayerWarpRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.command.PlayerWarpCommands;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpBrowseMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpCategoriesMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpEditorSubLayouts;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpEditorView;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpIconMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpListMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpManageMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpPeopleMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui.PlayerWarpViewMenu;
import com.uxplima.uxmessentials.playerwarps.adapter.inbound.listener.PlayerwarpsJoinListener;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.BukkitRatingRewardGranter;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.MailRentMailer;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.PlayerWarpLegacyMigration;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.RandomOrderSweep;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.ReceiptedPlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.RentSweep;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.SponsorExpirySweep;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.TeleportPlayerWarpAdapter;
import com.uxplima.uxmessentials.playerwarps.application.ArchivePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.BuySponsorship;
import com.uxplima.uxmessentials.playerwarps.application.EditPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.FavouritePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.ListPlayerWarps;
import com.uxplima.uxmessentials.playerwarps.application.ManageBans;
import com.uxplima.uxmessentials.playerwarps.application.ManageMembers;
import com.uxplima.uxmessentials.playerwarps.application.ManageWhitelist;
import com.uxplima.uxmessentials.playerwarps.application.PlayerWarpHopResolver;
import com.uxplima.uxmessentials.playerwarps.application.PlayerWarpHops;
import com.uxplima.uxmessentials.playerwarps.application.PlayerWarpQuota;
import com.uxplima.uxmessentials.playerwarps.application.PlayerWarpWorldLimit;
import com.uxplima.uxmessentials.playerwarps.application.PurgeArchivedRentWarps;
import com.uxplima.uxmessentials.playerwarps.application.RatePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.RatingRewardConfig;
import com.uxplima.uxmessentials.playerwarps.application.RatingRewards;
import com.uxplima.uxmessentials.playerwarps.application.RentConfig;
import com.uxplima.uxmessentials.playerwarps.application.RentPolicy;
import com.uxplima.uxmessentials.playerwarps.application.RentReminders;
import com.uxplima.uxmessentials.playerwarps.application.SetPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.SetPlayerWarpVisibility;
import com.uxplima.uxmessentials.playerwarps.application.SettleRent;
import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.TransferPlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.UsePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.WarpAuthorization;
import com.uxplima.uxmessentials.playerwarps.application.WithdrawEarnings;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpBrowse;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpPasswordStore;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpTeleporter;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpBanStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpFavouriteStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpMemberStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingRewardStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingStore;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpWhitelistStore;
import com.uxplima.uxmessentials.playerwarps.domain.BayesianRating;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.RewardSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts;
import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.application.PasswordAttempts;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.application.TeleportHopGate;
import com.uxplima.uxmessentials.warps.adapter.outbound.BukkitWarpSafetyChecker;
import com.uxplima.uxmessentials.warps.application.port.WarpSafetyChecker;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerwarpsWiring {

    private static final int DEFAULT_LIMIT = 3;
    private static final int DEFAULT_CONFIDENCE = 10;
    private static final long MAX_HARD_DELETE_DAYS = 36_500L;
    private static final long MAX_RESHUFFLE_MINUTES = 525_600L;

    private PlayerwarpsWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            TeleportEngine teleportEngine,
            PaidTeleports paid,
            com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus bus,
            CrossServerHops hops,
            Optional<String> recordedServer,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable WarpEditorView
                    editorView,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerWarpRepositoryHandle
                    playerWarpHandle,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerWarpGoToHandle
                    playerWarpGoTo,
            com.uxplima.uxmessentials.warps.adapter.@org.jspecify.annotations.Nullable WarpTeleportRegistry
                    teleportRegistry,
            GuiText guiText,
            GuiLayouts guiLayouts,
            TextInput textInput,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            @org.jspecify.annotations.Nullable EconomyProvider economyProvider,
            @org.jspecify.annotations.Nullable CurrencyRegistry economyCurrencies,
            @org.jspecify.annotations.Nullable CurrencyBackendRegistry economyBackends,
            boolean allowNonAtomicRecurring) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(teleportEngine, "teleportEngine");
        Objects.requireNonNull(paid, "paid");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(hops, "hops");
        Objects.requireNonNull(recordedServer, "recordedServer");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        Runnable legacyMigration = new PlayerWarpLegacyMigration(plugin, persistence, kernel, recordedServer)::run;
        com.uxplima.uxmessentials.persistence.playerwarps.CachedPlayerWarpRepository cached =
                PlayerWarpRepositories.cachedConcrete(
                        persistence,
                        com.uxplima.uxmessentials.shared.adapter.outbound.lookup.PlayerNames.resolver(
                                kernel.playerLookup()));
        bus.registry().register(com.uxplima.uxmessentials.shared.adapter.outbound.bus.PlayerWarpSync.listener(cached));
        bus.registry().registerPlayerCacheDrop(cached::invalidateAll);
        PlayerWarpRepository repository =
                com.uxplima.uxmessentials.shared.adapter.outbound.bus.PlayerWarpSync.repository(
                        cached, bus.publisher());
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        com.uxplima.uxmessentials.warps.adapter.WarpTeleportRegistry registry = teleportRegistry != null
                ? teleportRegistry
                : new com.uxplima.uxmessentials.warps.adapter.WarpTeleportRegistry();
        PlayerWarpTeleporter teleporter = new TeleportPlayerWarpAdapter(teleportEngine, registry, kernel.scheduler());
        PlayerWarpQuota quota = new PlayerWarpQuota(kernel.permissions(), defaultLimit(ctx));
        Optional<PlayerWarpEconomy> economy =
                playerWarpEconomy(ctx, persistence, kernel, economyProvider, economyCurrencies, economyBackends);
        WarpMemberStore memberStore = PlayerWarpRepositories.memberStore(persistence, kernel.log());
        WarpAuthorization warpAuthorization = new WarpAuthorization(memberStore);
        WarpBanStore banStore = PlayerWarpRepositories.banStore(persistence);
        WarpWhitelistStore whitelistStore = PlayerWarpRepositories.whitelistStore(persistence, Clock.systemUTC());
        PlayerWarpPasswordStore passwordStore = PlayerWarpRepositories.passwordStore(persistence);
        String localServerId = bus.publisher().serverId();
        BukkitWarpSafetyChecker blocks = new BukkitWarpSafetyChecker();
        OwningThreadReads reads = OwningThreadReads.onServer(kernel.scheduler(), plugin, kernel.log());
        WarpSafetyChecker safety = position -> reads.at(position, () -> blocks.isSafe(position), false, false);
        PlayerWarpHopResolver hopResolver = new PlayerWarpHopResolver(
                repository,
                teleporter,
                economy,
                safety,
                kernel.permissions(),
                notifier,
                kernel.scheduler(),
                localServerId);
        Optional<HopDepartures> departures = Optional.empty();
        if (ctx.config().getBoolean("cross-server.enabled", false)) {
            hops.register(hopResolver);
            departures = Optional.of(hops.departures(new TeleportHopGate(teleportEngine)));
        }
        UsePlayerWarp usePlayerWarp = new UsePlayerWarp(
                repository,
                teleporter,
                notifier,
                safety,
                kernel.permissions(),
                banStore,
                memberStore,
                whitelistStore,
                passwordStore,
                PasswordAttempts.fromConfig(ctx.config(), Clock.systemUTC()),
                economy,
                localServerId,
                new PlayerWarpHops(departures, hops.charges(), hopResolver, notifier),
                Clock.systemUTC(),
                paid,
                kernel.log());
        if (playerWarpHandle != null) {
            playerWarpHandle.bind(repository);
        }
        if (playerWarpGoTo != null) {
            playerWarpGoTo.bind(
                    kernel.scheduler(),
                    (viewer, owner, name) -> usePlayerWarp.useFor(
                            viewer, owner, com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName.of(name)));
        }
        WorldBlacklist worldBlacklist = worldBlacklist(ctx.config());
        SetPlayerWarp setPlayerWarp = new SetPlayerWarp(
                repository,
                quota,
                notifier,
                kernel.events(),
                kernel.gate(),
                Clock.systemUTC(),
                worldBlacklist,
                recordedServer);
        ArchivePlayerWarp archivePlayerWarp = new ArchivePlayerWarp(
                repository, warpAuthorization, notifier, kernel.events(), kernel.gate(), Clock.systemUTC());
        SetPlayerWarpVisibility visibility = new SetPlayerWarpVisibility(repository, notifier, Clock.systemUTC());
        WarpRatingStore ratingStore = PlayerWarpRepositories.ratingStore(persistence);
        WarpFavouriteStore favouriteStore = PlayerWarpRepositories.favouriteStore(persistence, Clock.systemUTC());
        Optional<RatingRewards> ratingRewards = ratingRewards(ctx, kernel, persistence, economy);
        RatePlayerWarp ratePlayerWarp = new RatePlayerWarp(
                repository,
                ratingStore,
                notifier,
                new BayesianRating(ratingConfidence(ctx)),
                Clock.systemUTC(),
                ratingRewards);
        FavouritePlayerWarp favouritePlayerWarp = new FavouritePlayerWarp(repository, favouriteStore, notifier);
        ManageMembers manageMembers =
                new ManageMembers(repository, warpAuthorization, memberStore, notifier, Clock.systemUTC());
        ManageWhitelist manageWhitelist = new ManageWhitelist(repository, warpAuthorization, whitelistStore, notifier);
        ManageBans manageBans = new ManageBans(repository, warpAuthorization, banStore, notifier, Clock.systemUTC());
        WithdrawEarnings withdrawEarnings = new WithdrawEarnings(repository, warpAuthorization, notifier, economy);
        PlayerWarpWorldLimit worldLimit = new PlayerWarpWorldLimit(quota, repository, notifier, worldBlacklist);
        EditPlayerWarp editPlayerWarp = new EditPlayerWarp(
                repository, warpAuthorization, notifier, passwordStore, Clock.systemUTC(), recordedServer, worldLimit);
        TransferPlayerWarp transferPlayerWarp =
                new TransferPlayerWarp(repository, warpAuthorization, quota, worldLimit, notifier, Clock.systemUTC());
        SponsorConfig sponsorConfig = sponsorConfig(ctx, kernel, economy);
        PlayerWarpBrowse browse = PlayerWarpRepositories.browse(
                persistence,
                Clock.systemUTC(),
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.PlayerNames.resolver(kernel.playerLookup()));
        BuySponsorship buySponsorship =
                new BuySponsorship(repository, warpAuthorization, economy, notifier, sponsorConfig, Clock.systemUTC());
        PlayerWarpListMenu listMenu = buildGui(
                plugin,
                kernel,
                repository,
                setPlayerWarp,
                visibility,
                archivePlayerWarp,
                guiText,
                guiLayouts,
                textInput,
                menus,
                recordedServer,
                worldLimit);
        listMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        PlayerWarpViewMenu[] viewHolder = new PlayerWarpViewMenu[1];
        PlayerWarpBrowseMenu browseMenu = new PlayerWarpBrowseMenu(
                menus,
                kernel.scheduler(),
                browse,
                usePlayerWarp,
                kernel.messages(),
                (viewer, name) -> viewHolder[0].open(viewer, name),
                sponsorConfig);
        PlayerWarpManageMenu[] manageHolder = new PlayerWarpManageMenu[1];
        PlayerWarpViewMenu viewMenu = new PlayerWarpViewMenu(
                menus,
                kernel.scheduler(),
                repository,
                favouriteStore,
                memberStore,
                usePlayerWarp,
                favouritePlayerWarp,
                ratePlayerWarp,
                kernel.messages(),
                notifier,
                browseMenu::open,
                (viewer, name) -> manageHolder[0].open(viewer, name));
        viewHolder[0] = viewMenu;
        PlayerWarpPeopleMenu[] peopleHolder = new PlayerWarpPeopleMenu[1];
        PlayerWarpIconMenu[] iconHolder = new PlayerWarpIconMenu[1];
        PlayerWarpManageMenu manageMenu = new PlayerWarpManageMenu(
                menus,
                kernel.scheduler(),
                repository,
                warpAuthorization,
                editPlayerWarp,
                withdrawEarnings,
                transferPlayerWarp,
                archivePlayerWarp,
                buySponsorship,
                kernel.playerLookup(),
                kernel.messages(),
                notifier,
                sponsorConfig,
                viewMenu::open,
                (viewer, name) -> peopleHolder[0].openMembers(viewer, name),
                (viewer, name) -> peopleHolder[0].openWhitelist(viewer, name),
                (viewer, name) -> peopleHolder[0].openBans(viewer, name),
                (viewer, name) -> iconHolder[0].open(viewer, name));
        manageHolder[0] = manageMenu;
        PlayerWarpIconMenu iconMenu =
                new PlayerWarpIconMenu(menus, kernel.scheduler(), editPlayerWarp, manageMenu::open);
        iconHolder[0] = iconMenu;
        PlayerWarpPeopleMenu peopleMenu = new PlayerWarpPeopleMenu(
                menus,
                kernel.scheduler(),
                repository,
                kernel.playerLookup(),
                memberStore,
                whitelistStore,
                banStore,
                manageMembers,
                manageWhitelist,
                manageBans,
                kernel.messages(),
                notifier,
                manageMenu::open);
        peopleHolder[0] = peopleMenu;
        PlayerWarpCategoriesMenu categoriesMenu = new PlayerWarpCategoriesMenu(
                menus,
                kernel.scheduler(),
                com.uxplima.uxmessentials.persistence.warps.WarpRepositories.categories(persistence),
                kernel.messages(),
                browse,
                browseMenu::open,
                (viewer, name) -> viewHolder[0].open(viewer, name),
                sponsorConfig);
        browseMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        viewMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        manageMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        peopleMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        categoriesMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        iconMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        guiRegistry.register(new ManagementGuiEntry(
                "playerwarps",
                PlayerwarpsMessageKey.PWARP_GUI_LIST_TITLE,
                org.bukkit.Material.ENDER_PEARL,
                PlayerWarpListMenu.MANAGE_PERMISSION,
                listMenu::open));
        PlayerWarpServices services = assemble(
                kernel,
                repository,
                usePlayerWarp,
                setPlayerWarp,
                archivePlayerWarp,
                visibility,
                ratePlayerWarp,
                favouritePlayerWarp,
                manageMembers,
                manageWhitelist,
                manageBans,
                withdrawEarnings,
                editPlayerWarp,
                transferPlayerWarp,
                buySponsorship,
                sponsorConfig,
                notifier,
                editorView,
                listMenu,
                browseMenu,
                categoriesMenu);
        RentSweep rentSweep = buildRentSweep(
                ctx,
                persistence,
                kernel,
                repository,
                economy,
                economyCurrencies,
                economyBackends,
                allowNonAtomicRecurring);
        SponsorExpirySweep sponsorSweep = buildSponsorSweep(ctx, kernel, repository, sponsorConfig);
        RandomOrderSweep randomOrderSweep = new RandomOrderSweep(
                PlayerWarpRepositories.shuffle(persistence),
                kernel.scheduler(),
                randomSortRound(ctx),
                Clock.systemUTC(),
                kernel.log());
        PlayerwarpsJoinListener joinWarmer = new PlayerwarpsJoinListener(repository, kernel.scheduler());
        return new Wired(
                PlayerWarpCommands.all(services, kernel.messages()),
                List.of(joinWarmer),
                repository,
                browse,
                quota,
                setPlayerWarp,
                editPlayerWarp,
                archivePlayerWarp,
                rentSweep,
                sponsorSweep,
                randomOrderSweep,
                legacyMigration,
                cached);
    }

    private static @org.jspecify.annotations.Nullable RentSweep buildRentSweep(
            ModuleContext ctx,
            Persistence persistence,
            KernelPorts kernel,
            PlayerWarpRepository repository,
            Optional<PlayerWarpEconomy> economy,
            @org.jspecify.annotations.Nullable CurrencyRegistry currencies,
            @org.jspecify.annotations.Nullable CurrencyBackendRegistry backends,
            boolean allowNonAtomicRecurring) {
        RentConfig config = rentConfig(ctx);
        if (!config.enabled()) {
            return null;
        }
        if (economy.isEmpty() || currencies == null || backends == null) {
            kernel.log().warn("event=playerwarp_rent_no_economy detail=rent_enabled_but_economy_absent_sweep_off");
            return null;
        }
        if (!rentChargeAccepted(config.currencyId(), currencies, backends, allowNonAtomicRecurring, kernel.log())) {
            return null;
        }
        Clock clock = Clock.systemUTC();
        SettleRent settle = new SettleRent(repository, economy.orElseThrow(), new RentPolicy(), config, clock);
        MailRentMailer mailer =
                new MailRentMailer(MessagingStores.mail(persistence), kernel.messages(), clock, kernel.log());
        RentReminders reminders = new RentReminders(repository, mailer, config, clock);
        Duration interval = Duration.ofMinutes(Math.max(1L, ctx.config().getLong("rent.check-interval-minutes", 60L)));
        PurgeArchivedRentWarps purge = new PurgeArchivedRentWarps(
                repository, economy.orElseThrow(), kernel.events(), config, clock, kernel.log());
        return new RentSweep(
                repository, settle, reminders, purge, config, kernel.scheduler(), interval, clock, kernel.log());
    }

    static boolean rentChargeAccepted(
            String currencyId,
            CurrencyRegistry currencies,
            CurrencyBackendRegistry backends,
            boolean allowNonAtomic,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        try {
            RecurringChargePolicy.validate(currencies, backends, Set.of(CurrencyId.of(currencyId)), allowNonAtomic);
            return true;
        } catch (IllegalStateException refused) {
            log.error("event=playerwarp_rent_refused currency=" + currencyId + " detail=sweep_off", refused);
            return false;
        }
    }

    private static Duration randomSortRound(ModuleContext ctx) {
        long minutes = ctx.config().getLong("random-sort.reshuffle-minutes", 60L);
        return Duration.ofMinutes(Math.clamp(minutes, 0L, MAX_RESHUFFLE_MINUTES));
    }

    private static @org.jspecify.annotations.Nullable SponsorExpirySweep buildSponsorSweep(
            ModuleContext ctx, KernelPorts kernel, PlayerWarpRepository repository, SponsorConfig config) {
        if (!config.enabled()) {
            return null;
        }
        Duration interval =
                Duration.ofMinutes(Math.max(1L, ctx.config().getLong("sponsor.check-interval-minutes", 60L)));
        return new SponsorExpirySweep(
                repository, config, kernel.scheduler(), interval, Clock.systemUTC(), kernel.log());
    }

    private static SponsorConfig sponsorConfig(
            ModuleContext ctx, KernelPorts kernel, Optional<PlayerWarpEconomy> economy) {
        var cfg = ctx.config();
        boolean enabled = cfg.getBoolean("sponsor.enabled", false);
        if (enabled && economy.isEmpty()) {
            kernel.log().warn("event=playerwarp_sponsor_no_economy detail=sponsor_enabled_but_economy_absent_off");
            enabled = false;
        }
        return new SponsorConfig(
                enabled,
                Math.max(0, cfg.getInt("sponsor.slots", 5)),
                Math.max(1, cfg.getInt("sponsor.duration-days", 7)),
                BigDecimal.valueOf(Math.max(0L, cfg.getLong("sponsor.price", 1000L))),
                cfg.getString("sponsor.currency", "default"),
                Math.max(1, cfg.getInt("sponsor.max-concurrent-per-player", 1)),
                Duration.ofDays(Math.max(0L, cfg.getLong("sponsor.cooldown-days", 3L))));
    }

    private static RentConfig rentConfig(ModuleContext ctx) {
        var cfg = ctx.config();
        return new RentConfig(
                cfg.getBoolean("rent.enabled", false),
                BigDecimal.valueOf(Math.max(0L, cfg.getLong("rent.amount", 100L))),
                cfg.getString("rent.currency", "default"),
                Duration.ofDays(Math.max(1L, cfg.getLong("rent.period-days", 7L))),
                Duration.ofDays(Math.max(0L, cfg.getLong("rent.grace-days", 3L))),
                Duration.ofDays(
                        Math.min(MAX_HARD_DELETE_DAYS, Math.max(0L, cfg.getLong("rent.hard-delete-after-days", 0L)))),
                reminderWindows(cfg.getStringList("rent.reminder-hours", List.of("24", "12", "6", "1"))),
                Set.copyOf(cfg.getStringList("rent.exempt.players", List.of())),
                Set.copyOf(cfg.getStringList("rent.exempt.categories", List.of())),
                Set.copyOf(cfg.getStringList("rent.exempt.worlds", List.of())));
    }

    private static List<Duration> reminderWindows(List<String> hours) {
        List<Duration> windows = new java.util.ArrayList<>();
        for (String hour : hours) {
            try {
                long value = Long.parseLong(hour.strip());
                if (value > 0) {
                    windows.add(Duration.ofHours(value));
                }
            } catch (NumberFormatException ignored) {
                // ignored
            }
        }
        return List.copyOf(windows);
    }

    private static Optional<PlayerWarpEconomy> playerWarpEconomy(
            ModuleContext ctx,
            Persistence persistence,
            KernelPorts kernel,
            @org.jspecify.annotations.Nullable EconomyProvider economyProvider,
            @org.jspecify.annotations.Nullable CurrencyRegistry economyCurrencies,
            @org.jspecify.annotations.Nullable CurrencyBackendRegistry economyBackends) {
        if (economyProvider == null || economyCurrencies == null || economyBackends == null) {
            return Optional.empty();
        }
        double rawCutPercent = ctx.config().getDouble("payout.cut-percent", 10.0);
        if (rawCutPercent < 0.0 || rawCutPercent > 100.0) {
            kernel.log().warn("event=playerwarp_cut_percent_clamped configured={} clamped_to=[0,100]", rawCutPercent);
        }
        BigDecimal cutPercent = BigDecimal.valueOf(rawCutPercent);
        boolean autoPayout = ctx.config().getBoolean("payout.auto-payout", false);
        PlayerWarpEconomy economy = new JooqPlayerWarpEconomy(
                persistence,
                economyProvider,
                economyCurrencies,
                economyBackends,
                new JooqPlayerWarpEconomy.PayoutConfig(cutPercent, autoPayout),
                kernel.playerLookup()::isOnline,
                kernel.log());
        return Optional.of(new ReceiptedPlayerWarpEconomy(
                economy, economyCurrencies, new ChargeReceipts(kernel.messages(), kernel.messageSink())));
    }

    private static PlayerWarpListMenu buildGui(
            Plugin plugin,
            KernelPorts kernel,
            PlayerWarpRepository repository,
            SetPlayerWarp setPlayerWarp,
            SetPlayerWarpVisibility visibility,
            ArchivePlayerWarp archivePlayerWarp,
            GuiText guiText,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            Optional<String> recordedServer,
            PlayerWarpWorldLimit worldLimit) {
        PlayerWarpEditorSubLayouts subLayouts = PlayerWarpEditorSubLayouts.load(
                plugin.getDataFolder().toPath(), "playerwarps", "pwarp-editor", kernel.log());
        EntityEditorLayout editorLayout =
                guiLayouts.loadEntityEditor("playerwarps", "pwarp-editor", editorCodeDefault());
        PlayerWarpListMenu[] listHolder = new PlayerWarpListMenu[1];
        PlayerWarpEditorView editor = new PlayerWarpEditorView(
                menus,
                guiText,
                new PaperScheduler(plugin),
                repository,
                visibility,
                archivePlayerWarp,
                textInput,
                kernel.messages(),
                editorLayout,
                subLayouts,
                (player, viewer) -> listHolder[0].open(player, viewer),
                recordedServer,
                worldLimit);
        PlayerWarpListMenu listMenu = new PlayerWarpListMenu(
                menus,
                kernel.scheduler(),
                kernel.permissions(),
                kernel.messages(),
                repository,
                setPlayerWarp,
                textInput,
                editor);
        listHolder[0] = listMenu;
        return listMenu;
    }

    private static final List<Integer> EDITOR_PROPERTY_SLOTS = List.of(10, 11, 12, 13, 14, 15, 19, 20, 21, 22);

    private static EntityEditorLayout editorCodeDefault() {
        return new EntityEditorLayout(
                6,
                EDITOR_PROPERTY_SLOTS,
                49,
                java.util.OptionalInt.of(53),
                org.bukkit.Material.FEATHER,
                org.bukkit.Material.BARRIER,
                org.bukkit.Material.GRAY_STAINED_GLASS_PANE);
    }

    private static PlayerWarpServices assemble(
            KernelPorts kernel,
            PlayerWarpRepository repository,
            UsePlayerWarp usePlayerWarp,
            SetPlayerWarp setPlayerWarp,
            ArchivePlayerWarp archivePlayerWarp,
            SetPlayerWarpVisibility visibility,
            RatePlayerWarp ratePlayerWarp,
            FavouritePlayerWarp favouritePlayerWarp,
            ManageMembers manageMembers,
            ManageWhitelist manageWhitelist,
            ManageBans manageBans,
            WithdrawEarnings withdrawEarnings,
            EditPlayerWarp editPlayerWarp,
            TransferPlayerWarp transferPlayerWarp,
            BuySponsorship buySponsorship,
            SponsorConfig sponsorConfig,
            Notifier notifier,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable WarpEditorView
                    editorView,
            PlayerWarpListMenu listMenu,
            PlayerWarpBrowseMenu browseMenu,
            PlayerWarpCategoriesMenu categoriesMenu) {
        return new PlayerWarpServices(
                setPlayerWarp,
                archivePlayerWarp,
                usePlayerWarp,
                new ListPlayerWarps(repository, notifier),
                visibility,
                kernel.playerLookup(),
                repository,
                editorView,
                kernel.scheduler(),
                listMenu,
                browseMenu,
                categoriesMenu,
                ratePlayerWarp,
                favouritePlayerWarp,
                manageMembers,
                manageWhitelist,
                manageBans,
                withdrawEarnings,
                editPlayerWarp,
                transferPlayerWarp,
                buySponsorship,
                sponsorConfig);
    }

    private static int defaultLimit(ModuleContext ctx) {
        return Math.max(0, ctx.config().getInt("default-limit", DEFAULT_LIMIT));
    }

    private static int ratingConfidence(ModuleContext ctx) {
        return Math.max(0, ctx.config().getInt("ratings.confidence", DEFAULT_CONFIDENCE));
    }

    private static Optional<RatingRewards> ratingRewards(
            ModuleContext ctx, KernelPorts kernel, Persistence persistence, Optional<PlayerWarpEconomy> economy) {
        RatingRewardConfig config = ratingRewardConfig(ctx);
        if (!config.enabled()) {
            return Optional.empty();
        }
        WarpRatingRewardStore store = PlayerWarpRepositories.ratingRewardStore(persistence);
        BukkitRatingRewardGranter granter = new BukkitRatingRewardGranter(
                economy, kernel.scheduler(), new BukkitClickCommandRunner(), kernel.log());
        return Optional.of(new RatingRewards(store, granter, config));
    }

    private static RatingRewardConfig ratingRewardConfig(ModuleContext ctx) {
        ConfigStore cfg = ctx.config();
        boolean enabled = cfg.getBoolean("ratings.rewards.enabled", false);
        return new RatingRewardConfig(
                enabled, rewardSpec(cfg, "ratings.rewards.rater"), rewardSpec(cfg, "ratings.rewards.owner"));
    }

    public static WorldBlacklist worldBlacklist(ConfigStore playerwarpsConfig) {
        return WorldBlacklist.of(playerwarpsConfig.getStringList("world-blacklist", List.of()));
    }

    private static RewardSpec rewardSpec(ConfigStore cfg, String base) {
        BigDecimal money = BigDecimal.valueOf(Math.max(0L, cfg.getLong(base + ".money", 0L)));
        return RewardSpec.of(money, cfg.getString(base + ".currency", "default"), cfg.getString(base + ".command", ""));
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            PlayerWarpRepository repository,
            PlayerWarpBrowse browse,
            PlayerWarpQuota quota,
            SetPlayerWarp setPlayerWarp,
            EditPlayerWarp editPlayerWarp,
            ArchivePlayerWarp archivePlayerWarp,
            @org.jspecify.annotations.Nullable RentSweep rentSweep,
            @org.jspecify.annotations.Nullable SponsorExpirySweep sponsorSweep,
            RandomOrderSweep randomOrderSweep,
            Runnable legacyMigration,
            com.uxplima.uxmessentials.persistence.playerwarps.CachedPlayerWarpRepository cache) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(browse, "browse");
            Objects.requireNonNull(quota, "quota");
            Objects.requireNonNull(setPlayerWarp, "setPlayerWarp");
            Objects.requireNonNull(editPlayerWarp, "editPlayerWarp");
            Objects.requireNonNull(archivePlayerWarp, "archivePlayerWarp");
            Objects.requireNonNull(randomOrderSweep, "randomOrderSweep");
            Objects.requireNonNull(legacyMigration, "legacyMigration");
        }

        public void startBackgroundWork() {
            randomOrderSweep.start();
            if (rentSweep != null) {
                rentSweep.start();
            }
            if (sponsorSweep != null) {
                sponsorSweep.start();
            }
        }

        public void stop() {
            randomOrderSweep.stop();
            if (rentSweep != null) {
                rentSweep.stop();
            }
            if (sponsorSweep != null) {
                sponsorSweep.stop();
            }
        }
    }
}
