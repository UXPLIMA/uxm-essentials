package com.uxplima.uxmessentials.homes.adapter;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.bootstrap.di.CloseableResources;
import com.uxplima.uxmessentials.homes.adapter.inbound.command.HomeCommands;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeActionMenu;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeInvitesMenu;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeListLayout;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeListMenu;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.HomeMenus;
import com.uxplima.uxmessentials.homes.adapter.inbound.gui.IconSelectorLayout;
import com.uxplima.uxmessentials.homes.adapter.inbound.listener.HomesJoinListener;
import com.uxplima.uxmessentials.homes.adapter.outbound.HomeServerAdoption;
import com.uxplima.uxmessentials.homes.adapter.outbound.SafeLocationGuard;
import com.uxplima.uxmessentials.homes.adapter.outbound.TeleportHomeAdapter;
import com.uxplima.uxmessentials.homes.adapter.outbound.api.HomeApiWrites;
import com.uxplima.uxmessentials.homes.application.CreateHomeAtSlot;
import com.uxplima.uxmessentials.homes.application.DeleteHome;
import com.uxplima.uxmessentials.homes.application.HomeAdmin;
import com.uxplima.uxmessentials.homes.application.HomeCharge;
import com.uxplima.uxmessentials.homes.application.HomeChargeSettings;
import com.uxplima.uxmessentials.homes.application.HomeHopResolver;
import com.uxplima.uxmessentials.homes.application.HomeHops;
import com.uxplima.uxmessentials.homes.application.HomeQuota;
import com.uxplima.uxmessentials.homes.application.InviteToHome;
import com.uxplima.uxmessentials.homes.application.ListHomeInvites;
import com.uxplima.uxmessentials.homes.application.ListHomes;
import com.uxplima.uxmessentials.homes.application.RelocateHome;
import com.uxplima.uxmessentials.homes.application.RenameHome;
import com.uxplima.uxmessentials.homes.application.SetHomeIcon;
import com.uxplima.uxmessentials.homes.application.SetHomeServer;
import com.uxplima.uxmessentials.homes.application.SetHomeVisibility;
import com.uxplima.uxmessentials.homes.application.TeleportHome;
import com.uxplima.uxmessentials.homes.application.UninviteFromHome;
import com.uxplima.uxmessentials.homes.application.VisitHome;
import com.uxplima.uxmessentials.homes.application.WorldBlacklistGuard;
import com.uxplima.uxmessentials.homes.application.port.HomeEconomy;
import com.uxplima.uxmessentials.homes.application.port.HomeInviteRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeTeleporter;
import com.uxplima.uxmessentials.homes.application.port.SethomeGuard;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeCost;
import com.uxplima.uxmessentials.persistence.homes.CachedHomeRepository;
import com.uxplima.uxmessentials.persistence.homes.HomeRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.HomeSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.claim.ClaimServiceImpl;
import com.uxplima.uxmessentials.shared.adapter.outbound.claim.LibraryClaims;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.application.claim.AlwaysAllowClaimService;
import com.uxplima.uxmessentials.shared.application.claim.ClaimPolicySettings;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaReduction;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.application.TeleportHopGate;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomesWiring {

    private static final int DEFAULT_HOME_LIMIT = 3;
    private static final int DEFAULT_UNLIMITED_MAX = 1000;
    private static final String DEFAULT_DATE_FORMAT = "dd/MM/yyyy HH:mm";
    private static final int DEFAULT_MIDAIR_GROUND_DEPTH = 5;

    private HomesWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            TeleportEngine teleportEngine,
            PaidTeleports paid,
            Optional<HomeEconomy> homeEconomy,
            Bus bus,
            CrossServerHops hops,
            boolean recordsServer,
            NetworkPresence presence,
            GuiLayouts guiLayouts,
            CloseableResources resources,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            ClaimProvidersConfig claimProviders) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(teleportEngine, "teleportEngine");
        Objects.requireNonNull(paid, "paid");
        Objects.requireNonNull(homeEconomy, "homeEconomy");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(hops, "hops");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(claimProviders, "claimProviders");
        KernelPorts kernel = ctx.kernel();
        CachedHomeRepository cached = HomeRepositories.cachedConcrete(persistence);
        bus.registry().register(HomeSync.listener(cached));
        bus.registry().registerPlayerCacheDrop(cached::invalidateAll);
        HomeRepository repository = HomeSync.repository(cached, bus.publisher());
        HomeInviteRepository invites = HomeRepositories.homeInviteRepository(persistence);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        HomeQuota quota = new HomeQuota(kernel.permissions(), defaultLimit(ctx), limitMode(ctx));
        HomeTeleporter teleporter = new TeleportHomeAdapter(teleportEngine, kernel.scheduler());
        SafeLocationGuard safeGuard = buildSafeGuard(plugin, ctx);
        ClaimService claimService = buildClaimService(plugin, ctx, kernel, claimProviders);
        String localServer = hops.server();
        HomeHops homeHops = HomeHops.local(kernel.playerLookup(), localServer, recordsServer);
        if (ctx.config().getBoolean("cross-server.enabled", false)) {
            hops.register(new HomeHopResolver(
                    repository,
                    teleporter,
                    homeEconomy,
                    safeGuard,
                    claimService,
                    ctx.config().getBoolean("confirm-unsafe-teleport", true),
                    kernel.permissions(),
                    notifier,
                    kernel.scheduler(),
                    localServer));
            homeHops = new HomeHops(
                    Optional.of(hops.departures(new TeleportHopGate(teleportEngine))),
                    kernel.playerLookup(),
                    localServer,
                    recordsServer);
        }
        SetHomeServer setHomeServer = new SetHomeServer(
                HomeRepositories.servers(persistence),
                notifier,
                presence,
                () -> {
                    cached.invalidateAll();
                    bus.publisher().publish(HomeSync.everyOwnerChanged(localServer));
                },
                kernel.log(),
                NetworkConfig.DEFAULT_SERVER_ID);
        HomeServices services = assemble(
                plugin,
                ctx,
                repository,
                invites,
                notifier,
                quota,
                teleporter,
                paid,
                homeEconomy,
                homeHops,
                safeGuard,
                claimService,
                setHomeServer,
                guiLayouts,
                textInput,
                menus,
                menuBindings);
        HomesJoinListener joinWarmer = new HomesJoinListener(repository, kernel.scheduler());
        return new Wired(
                HomeCommands.all(services, kernel.messages(), kernel.scheduler()),
                List.of(joinWarmer),
                repository,
                quota,
                services.homeList(),
                services.apiWrites(),
                cached,
                homeHops::routes,
                new HomeServerAdoption(persistence, kernel, localServer, recordsServer, cached, bus.publisher()));
    }

    private static HomeServices assemble(
            Plugin plugin,
            ModuleContext ctx,
            HomeRepository repository,
            HomeInviteRepository invites,
            Notifier notifier,
            HomeQuota quota,
            HomeTeleporter teleporter,
            PaidTeleports paid,
            Optional<HomeEconomy> homeEconomy,
            HomeHops homeHops,
            SafeLocationGuard safeGuard,
            ClaimService claimService,
            SetHomeServer setHomeServer,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        KernelPorts kernel = ctx.kernel();
        Clock clock = Clock.systemUTC();
        int unlimitedMax = unlimitedMax(ctx);
        DateTimeFormatter dateFormat = dateFormat(ctx);
        String localServer = homeHops.localServer();
        Optional<String> recordedServer = homeHops.recordedServer();

        List<SethomeGuard> guards = buildGuards(ctx);
        HomeCharge charge = buildCharge(ctx, kernel, homeEconomy);
        CreateHomeAtSlot createHome = new CreateHomeAtSlot(
                repository,
                invites,
                quota,
                guards,
                notifier,
                kernel.events(),
                kernel.gate(),
                charge,
                unlimitedMax,
                clock,
                recordedServer);
        RelocateHome relocateHome = new RelocateHome(
                repository, quota, guards, notifier, kernel.events(), kernel.gate(), charge, clock, recordedServer);
        RenameHome renameHome = new RenameHome(repository, notifier, kernel.events(), clock);
        SetHomeIcon setHomeIcon = new SetHomeIcon(repository, notifier, kernel.events(), clock);
        SetHomeVisibility setHomeVisibility = new SetHomeVisibility(repository, notifier, kernel.events(), clock);
        DeleteHome deleteHome = new DeleteHome(repository, invites, notifier, kernel.events(), kernel.gate());
        HomeCharge freeCharge = new HomeCharge(kernel.permissions(), Optional.empty(), HomeChargeSettings.allFree());
        HomeApiWrites apiWrites = new HomeApiWrites(
                new CreateHomeAtSlot(
                        repository,
                        invites,
                        quota,
                        guards,
                        notifier,
                        kernel.events(),
                        kernel.gate(),
                        freeCharge,
                        unlimitedMax,
                        clock,
                        recordedServer),
                new RelocateHome(
                        repository,
                        quota,
                        guards,
                        notifier,
                        kernel.events(),
                        kernel.gate(),
                        freeCharge,
                        clock,
                        recordedServer),
                renameHome,
                deleteHome);
        TeleportHome teleportHome = new TeleportHome(repository, teleporter, notifier, charge, homeHops, paid);
        ListHomes listHomes = new ListHomes(repository);
        ListHomeInvites listHomeInvites = new ListHomeInvites(invites);
        InviteToHome inviteToHome = new InviteToHome(repository, invites, notifier);
        UninviteFromHome uninviteFromHome = new UninviteFromHome(invites, notifier);
        VisitHome visitHome = new VisitHome(repository, invites, teleporter, notifier, homeHops, teleportHome);

        boolean confirmDelete = ctx.config().getBoolean("confirm-delete", true);
        boolean confirmRelocate = ctx.config().getBoolean("confirm-relocate", false);
        boolean confirmUnsafeTeleport = ctx.config().getBoolean("confirm-unsafe-teleport", true);

        HomeListMenu[] listHolder = new HomeListMenu[1];
        HomeMenus[] iconHolder = new HomeMenus[1];
        HomeInvitesMenu[] invitesHolder = new HomeInvitesMenu[1];
        HomeActionMenu actionMenu = buildActionMenu(
                menus,
                kernel,
                notifier,
                teleportHome,
                deleteHome,
                relocateHome,
                renameHome,
                setHomeVisibility,
                repository,
                textInput,
                dateFormat,
                confirmDelete,
                confirmRelocate,
                confirmUnsafeTeleport,
                safeGuard,
                claimService,
                (player, home) -> iconHolder[0].openIcons(player, home),
                (player, home) -> invitesHolder[0].open(player, home),
                listHolder,
                homeHops);
        HomeMenus.ActionMenuOpener reopenAction = (player, viewer, home) -> actionMenu.open(player, home);
        HomeMenus homeMenus = new HomeMenus(
                menus,
                kernel.scheduler(),
                setHomeIcon,
                iconLayout(guiLayouts),
                listLayout(guiLayouts).fallbackIcon(),
                reopenAction);
        homeMenus.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        iconHolder[0] = homeMenus;
        HomeInvitesMenu invitesMenu = new HomeInvitesMenu(
                menus,
                kernel.scheduler(),
                kernel.messages(),
                listHomeInvites,
                inviteToHome,
                uninviteFromHome,
                kernel.playerLookup(),
                notifier,
                textInput,
                reopenAction);
        invitesMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        invitesHolder[0] = invitesMenu;
        actionMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        HomeListMenu listView = new HomeListMenu(
                menus,
                kernel.messages(),
                notifier,
                kernel.permissions(),
                kernel.scheduler(),
                listHomes,
                quota,
                createHome,
                safeGuard,
                claimService,
                listLayout(guiLayouts),
                unlimitedMax,
                dateFormat,
                (player, home) -> actionMenu.open(player, home),
                localServer);
        listView.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        listHolder[0] = listView;
        HomeAdmin homeAdmin =
                new HomeAdmin(repository, invites, teleporter, notifier, kernel.events(), clock, homeHops);
        return new HomeServices(
                listView,
                homeAdmin,
                visitHome,
                inviteToHome,
                uninviteFromHome,
                kernel.playerLookup(),
                repository,
                apiWrites,
                setHomeServer);
    }

    private static HomeActionMenu buildActionMenu(
            Menus menus,
            KernelPorts kernel,
            Notifier notifier,
            TeleportHome teleportHome,
            DeleteHome deleteHome,
            RelocateHome relocateHome,
            RenameHome renameHome,
            SetHomeVisibility setHomeVisibility,
            HomeRepository repository,
            TextInput textInput,
            DateTimeFormatter dateFormat,
            boolean confirmDelete,
            boolean confirmRelocate,
            boolean confirmUnsafeTeleport,
            SafeLocationGuard safeGuard,
            ClaimService claimService,
            java.util.function.BiConsumer<org.bukkit.entity.Player, com.uxplima.uxmessentials.homes.domain.Home>
                    openIconPicker,
            java.util.function.BiConsumer<org.bukkit.entity.Player, com.uxplima.uxmessentials.homes.domain.Home>
                    openInvites,
            HomeListMenu[] listHolder,
            HomeHops homeHops) {
        HomeActionMenu.Collaborators collaborators = new HomeActionMenu.Collaborators(
                menus,
                kernel.messages(),
                notifier,
                kernel.permissions(),
                kernel.scheduler(),
                teleportHome,
                deleteHome,
                relocateHome,
                renameHome,
                setHomeVisibility,
                repository,
                textInput,
                dateFormat,
                confirmDelete,
                confirmRelocate,
                confirmUnsafeTeleport,
                safeGuard.blockUnsafe(),
                (Position pos) -> safeGuard.isUnsafe(pos),
                claimService,
                openIconPicker,
                openInvites,
                player -> listHolder[0].open(player),
                homeHops);
        return new HomeActionMenu(collaborators);
    }

    private static HomeListLayout listLayout(GuiLayouts guiLayouts) {
        return guiLayouts.loadHomeList("homes", "home-list", HomeListLayout.codeDefault());
    }

    private static IconSelectorLayout iconLayout(GuiLayouts guiLayouts) {
        return guiLayouts.loadIconSelector("homes", "icon-selector", IconSelectorLayout.codeDefault());
    }

    private static int defaultLimit(ModuleContext ctx) {
        return Math.max(0, ctx.config().getInt("default-limit", DEFAULT_HOME_LIMIT));
    }

    private static QuotaReduction limitMode(ModuleContext ctx) {
        String raw = ctx.config().getString("limit-mode", "highest");
        return "stack".equalsIgnoreCase(raw) ? QuotaReduction.STACK : QuotaReduction.MAX;
    }

    private static int unlimitedMax(ModuleContext ctx) {
        return Math.max(1, ctx.config().getInt("unlimited-max", DEFAULT_UNLIMITED_MAX));
    }

    private static DateTimeFormatter dateFormat(ModuleContext ctx) {
        String pattern = ctx.config().getString("date-format", DEFAULT_DATE_FORMAT);
        return DateTimeFormatter.ofPattern(pattern).withZone(ZoneId.systemDefault());
    }

    private static ClaimService buildClaimService(
            Plugin plugin, ModuleContext ctx, KernelPorts kernel, ClaimProvidersConfig claimProviders) {
        boolean enabled = ctx.config().getBoolean("claims.enabled", true);
        if (!enabled) {
            return new AlwaysAllowClaimService();
        }
        boolean requireClaim = ctx.config().getBoolean("claims.require-claim", false);
        boolean blockForeignClaims = ctx.config().getBoolean("claims.block-foreign-claims", true);
        int foreignChunkDistance = Math.max(0, ctx.config().getInt("claims.foreign-claim-chunk-distance", 0));
        boolean checkTeleportAccess = ctx.config().getBoolean("claims.check-teleport-access", true);
        ClaimPolicySettings settings =
                new ClaimPolicySettings(requireClaim, blockForeignClaims, foreignChunkDistance, checkTeleportAccess);
        return new ClaimServiceImpl(
                LibraryClaims.detectAll(claimProviders, plugin, plugin.getServer(), kernel.log()), settings);
    }

    private static SafeLocationGuard buildSafeGuard(Plugin plugin, ModuleContext ctx) {
        boolean blockUnsafe = ctx.config().getBoolean("block-unsafe-sethome", true);
        boolean considerMidair = ctx.config().getBoolean("consider-midair-unsafe", true);
        int midairDepth = Math.max(1, ctx.config().getInt("midair-ground-depth", DEFAULT_MIDAIR_GROUND_DEPTH));
        return new SafeLocationGuard(plugin.getServer(), blockUnsafe, considerMidair, midairDepth);
    }

    private static List<SethomeGuard> buildGuards(ModuleContext ctx) {
        Set<String> disabledWorlds = new HashSet<>(ctx.config().getStringList("disabled-worlds", List.of()));
        return List.of(new WorldBlacklistGuard(disabledWorlds));
    }

    private static HomeCharge buildCharge(ModuleContext ctx, KernelPorts kernel, Optional<HomeEconomy> homeEconomy) {
        boolean economyEnabled = ctx.config().getBoolean("economy.enabled", false);
        if (!economyEnabled || homeEconomy.isEmpty()) {
            return new HomeCharge(kernel.permissions(), Optional.empty(), HomeChargeSettings.allFree());
        }
        String currency = ctx.config().getString("economy.currency", "default");
        HomeCost createCost = toCost(ctx.config().getDouble("economy.create-cost", 0), currency);
        HomeCost relocateCost = toCost(ctx.config().getDouble("economy.relocate-cost", 0), currency);
        HomeCost teleportCost = toCost(ctx.config().getDouble("economy.teleport-cost", 0), currency);
        HomeChargeSettings settings = new HomeChargeSettings(createCost, relocateCost, teleportCost);
        return new HomeCharge(kernel.permissions(), homeEconomy, settings);
    }

    private static HomeCost toCost(double raw, String currency) {
        BigDecimal amount = BigDecimal.valueOf(raw);
        return amount.signum() > 0 ? HomeCost.of(amount, currency) : HomeCost.free();
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            HomeRepository repository,
            HomeQuota quota,
            HomeListMenu listView,
            HomeApiWrites apiWrites,
            CachedHomeRepository cache,
            Predicate<Home> elsewhere,
            Runnable serverAdoption) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(quota, "quota");
            Objects.requireNonNull(listView, "listView");
            Objects.requireNonNull(apiWrites, "apiWrites");
            Objects.requireNonNull(elsewhere, "elsewhere");
            Objects.requireNonNull(serverAdoption, "serverAdoption");
        }
    }
}
