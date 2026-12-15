package com.uxplima.uxmessentials.moderation.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.moderation.adapter.inbound.command.ModerationCommands;
import com.uxplima.uxmessentials.moderation.adapter.inbound.command.ModerationGuiCommand;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.JailGuiViews;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.ModerationGuiViews;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.ModerationHistoryMenu;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.ModerationJailedMenu;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.PunishmentConfirmView;
import com.uxplima.uxmessentials.moderation.adapter.inbound.gui.PunishmentGuiFlow;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.CommandSpyListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.ExemptionWatch;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.FreezeMoveListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.LuckPermsExemptionChanges;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.ModerationJoinListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.ModerationLoginListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.MutedChatListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.MutedCommandListener;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.MutedCommandNamesRefresh;
import com.uxplima.uxmessentials.moderation.adapter.inbound.listener.OnlineMutesListener;
import com.uxplima.uxmessentials.moderation.adapter.outbound.BukkitCommandNames;
import com.uxplima.uxmessentials.moderation.adapter.outbound.BukkitSanctions;
import com.uxplima.uxmessentials.moderation.adapter.outbound.CombinedJailDirectory;
import com.uxplima.uxmessentials.moderation.adapter.outbound.ConfigJailDirectory;
import com.uxplima.uxmessentials.moderation.adapter.outbound.DiscordPunishmentAudit;
import com.uxplima.uxmessentials.moderation.adapter.outbound.InMemoryCommandSpyStore;
import com.uxplima.uxmessentials.moderation.adapter.outbound.JailServerAdoption;
import com.uxplima.uxmessentials.moderation.adapter.outbound.KnownAccountTraces;
import com.uxplima.uxmessentials.moderation.adapter.outbound.LoggingModerationAudit;
import com.uxplima.uxmessentials.moderation.adapter.outbound.PermissionSanctionBroadcast;
import com.uxplima.uxmessentials.moderation.adapter.outbound.PlayerLookupTargetResolver;
import com.uxplima.uxmessentials.moderation.adapter.outbound.RecordedExemptions;
import com.uxplima.uxmessentials.moderation.adapter.outbound.StoredNameHolders;
import com.uxplima.uxmessentials.moderation.adapter.outbound.api.ModerationApiWrites;
import com.uxplima.uxmessentials.moderation.application.AddressFilter;
import com.uxplima.uxmessentials.moderation.application.ApplyRemoteJail;
import com.uxplima.uxmessentials.moderation.application.ApplyRemoteKick;
import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.application.BanIp;
import com.uxplima.uxmessentials.moderation.application.CaseVariantAddresses;
import com.uxplima.uxmessentials.moderation.application.CaseVariantCopies;
import com.uxplima.uxmessentials.moderation.application.CaseVariantSanctions;
import com.uxplima.uxmessentials.moderation.application.CheckBan;
import com.uxplima.uxmessentials.moderation.application.CheckMute;
import com.uxplima.uxmessentials.moderation.application.ClearWarns;
import com.uxplima.uxmessentials.moderation.application.CommandSpy;
import com.uxplima.uxmessentials.moderation.application.DelJail;
import com.uxplima.uxmessentials.moderation.application.EnforceRemoteBan;
import com.uxplima.uxmessentials.moderation.application.EnforceRemoteIpBan;
import com.uxplima.uxmessentials.moderation.application.Freeze;
import com.uxplima.uxmessentials.moderation.application.IssueWarn;
import com.uxplima.uxmessentials.moderation.application.Jail;
import com.uxplima.uxmessentials.moderation.application.JailCountdown;
import com.uxplima.uxmessentials.moderation.application.JailHopAlerts;
import com.uxplima.uxmessentials.moderation.application.JailHopResolver;
import com.uxplima.uxmessentials.moderation.application.JailTransfer;
import com.uxplima.uxmessentials.moderation.application.Kick;
import com.uxplima.uxmessentials.moderation.application.KickAll;
import com.uxplima.uxmessentials.moderation.application.LanePermissions;
import com.uxplima.uxmessentials.moderation.application.ListAlts;
import com.uxplima.uxmessentials.moderation.application.ListBans;
import com.uxplima.uxmessentials.moderation.application.ListJailed;
import com.uxplima.uxmessentials.moderation.application.ListJails;
import com.uxplima.uxmessentials.moderation.application.ListMutes;
import com.uxplima.uxmessentials.moderation.application.Lockdown;
import com.uxplima.uxmessentials.moderation.application.LoginEnforcement;
import com.uxplima.uxmessentials.moderation.application.LoginGate;
import com.uxplima.uxmessentials.moderation.application.ModerationGuard;
import com.uxplima.uxmessentials.moderation.application.ModerationSessions;
import com.uxplima.uxmessentials.moderation.application.Mute;
import com.uxplima.uxmessentials.moderation.application.MutedCommandPolicy;
import com.uxplima.uxmessentials.moderation.application.NetworkFreeze;
import com.uxplima.uxmessentials.moderation.application.OnlineMutes;
import com.uxplima.uxmessentials.moderation.application.Punish;
import com.uxplima.uxmessentials.moderation.application.PunishmentStats;
import com.uxplima.uxmessentials.moderation.application.RepositoryJailGate;
import com.uxplima.uxmessentials.moderation.application.ResolveTemplate;
import com.uxplima.uxmessentials.moderation.application.ReviewBanHistory;
import com.uxplima.uxmessentials.moderation.application.ReviewMuteHistory;
import com.uxplima.uxmessentials.moderation.application.ReviewPunishmentStats;
import com.uxplima.uxmessentials.moderation.application.ReviewSanctionHistory;
import com.uxplima.uxmessentials.moderation.application.ReviewStaffHistory;
import com.uxplima.uxmessentials.moderation.application.ReviewWarns;
import com.uxplima.uxmessentials.moderation.application.SanctionDurationLimit;
import com.uxplima.uxmessentials.moderation.application.SanctionHistoryRecorder;
import com.uxplima.uxmessentials.moderation.application.SanctionSummary;
import com.uxplima.uxmessentials.moderation.application.Seen;
import com.uxplima.uxmessentials.moderation.application.SetJail;
import com.uxplima.uxmessentials.moderation.application.StaffRollback;
import com.uxplima.uxmessentials.moderation.application.StorageLane;
import com.uxplima.uxmessentials.moderation.application.TempBan;
import com.uxplima.uxmessentials.moderation.application.TempBanIp;
import com.uxplima.uxmessentials.moderation.application.TempWarn;
import com.uxplima.uxmessentials.moderation.application.ToggleJail;
import com.uxplima.uxmessentials.moderation.application.Unban;
import com.uxplima.uxmessentials.moderation.application.UnbanIp;
import com.uxplima.uxmessentials.moderation.application.Unjail;
import com.uxplima.uxmessentials.moderation.application.Unmute;
import com.uxplima.uxmessentials.moderation.application.WarnEscalator;
import com.uxplima.uxmessentials.moderation.application.port.CaseCopies;
import com.uxplima.uxmessentials.moderation.application.port.ExemptionSightings;
import com.uxplima.uxmessentials.moderation.application.port.FreezeSync;
import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.JailSync;
import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.application.port.SeenVisibility;
import com.uxplima.uxmessentials.persistence.lookup.JooqPlayerNameRepository;
import com.uxplima.uxmessentials.persistence.moderation.ModerationStores;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DurationPickerView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.ModerationSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.BusPermissionReads;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.ServerStoredPermissions;
import com.uxplima.uxmessentials.shared.application.IpAlts;
import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.hop.HopDepartures;
import com.uxplima.uxmessentials.shared.application.hop.port.HopGate;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.StoredPermissions;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationWiring {

    private static final com.uxplima.uxmessentials.shared.domain.PlayerRef BROADCAST_PREFIX_VIEWER =
            com.uxplima.uxmessentials.shared.domain.PlayerRef.system("console");

    private ModerationWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            AuditChannel auditChannel,
            Persistence persistence,
            GateSinks gates,
            Bus bus,
            CrossServerHops hops,
            boolean networked,
            GuiText guiText,
            GuiLayouts guiLayouts,
            TextInput textInput,
            PlayerPickerView picker,
            Menus menus,
            MenuBindings menuBindings,
            Path dataFolder,
            IpHistoryStore ipHistory,
            IpTokens ipTokens,
            RelayAddresses relays,
            NetworkPresence presence,
            SeenVisibility seenVisibility) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(gates, "gates");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(hops, "hops");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(picker, "picker");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(ipHistory, "ipHistory");
        Objects.requireNonNull(ipTokens, "ipTokens");
        Objects.requireNonNull(relays, "relays");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(seenVisibility, "seenVisibility");
        KernelPorts kernel = ctx.kernel();
        Clock clock = Clock.systemUTC();
        ModerationSettings settings = new ModerationSettings(ctx.config(), kernel.log());
        ModerationRepository repository = ModerationStores.repository(persistence);
        JailLocationStore jailLocations = ModerationStores.jailLocationStore(persistence);
        SanctionHistory sanctionHistory = ModerationStores.sanctionHistory(persistence);
        SanctionHistoryRecorder historyRecorder = new SanctionHistoryRecorder(sanctionHistory, clock);
        BukkitSanctions sanctions =
                new BukkitSanctions(plugin.getServer(), kernel.scheduler(), settings, jailLocations);
        ModerationGuard guard = new ModerationGuard(lanePermissions(plugin, kernel));
        InMemoryCommandSpyStore commandSpyStore = new InMemoryCommandSpyStore();
        SanctionSync sync = ModerationSync.publisher(bus.publisher());
        NetworkFreeze freezes = new NetworkFreeze(
                sanctions,
                networked ? ModerationSync.freezePublisher(bus.publisher()) : FreezeSync.NONE,
                presence,
                new Notifier(kernel.messages(), kernel.messageSink()),
                clock);
        bus.registry().register(ModerationSync.freezeListener(freezes::changedElsewhere));
        ApplyRemoteKick remoteKick =
                new ApplyRemoteKick(sanctions, presence, new Notifier(kernel.messages(), kernel.messageSink()));
        bus.registry().register(ModerationSync.kickListener(bus.publisher().serverId(), remoteKick::onKick));
        if (networked) {
            kernel.scheduler().onGlobal(() -> kernel.scheduler().onGlobal(freezes::announceCleared));
        }
        JailNetwork jailNetwork = jailNetwork(
                plugin, kernel, bus, repository, jailLocations, sanctions, hops, networked, presence, clock);
        CaseCopies caseCopies = ModerationStores.caseCopies(persistence);
        JooqPlayerNameRepository storedNames = new JooqPlayerNameRepository(persistence.dsl());
        CaseVariantSanctions caseVariants = new CaseVariantSanctions(
                repository,
                new StoredNameHolders(storedNames, kernel.playerLookup()::nameCase),
                settings.caseVariantSanctions(),
                caseCopies,
                new KnownAccountTraces(repository, storedNames, plugin.getServer()),
                new CaseVariantAddresses(
                        ipHistory,
                        ipTokens,
                        AddressFilter.of(settings.caseVariantAddressIgnore(), relays, kernel.log()),
                        settings.caseVariantAddressBusyAfter()));
        ExemptionSightings sightings = ModerationStores.exemptionSightings(persistence);
        ExemptionWatch exemptionWatch =
                new ExemptionWatch(sightings, presence.localServer(), kernel.scheduler(), kernel.log(), clock);
        if (LuckPermsAccess.isPresent(plugin.getServer())) {
            LuckPermsExemptionChanges.watch(plugin, plugin.getServer(), kernel.scheduler(), exemptionWatch);
        }
        StoredPermissions stored = storedPermissions(
                plugin,
                kernel,
                bus,
                networked,
                presence,
                new RecordedExemptions(sightings, kernel.scheduler(), kernel.log()));
        ModerationServices services = assemble(
                plugin,
                auditChannel,
                kernel,
                settings,
                repository,
                jailLocations,
                sanctionHistory,
                historyRecorder,
                sanctions,
                guard,
                commandSpyStore,
                sync,
                jailNetwork,
                freezes,
                ipHistory,
                ipTokens,
                relays,
                presence,
                seenVisibility,
                caseVariants,
                caseCopies,
                stored,
                clock);
        EnforceRemoteBan enforce = new EnforceRemoteBan(
                repository, sanctions, new Notifier(kernel.messages(), kernel.messageSink()), clock, caseVariants);
        EnforceRemoteIpBan enforceIp = new EnforceRemoteIpBan(
                repository, sanctions, guard, new Notifier(kernel.messages(), kernel.messageSink()), clock);
        OnlineMutes mutePolicy = new OnlineMutes(repository, kernel.scheduler(), clock, kernel.log());
        bus.registry()
                .register(ModerationSync.listener(
                        enforce::onRemoteBan, enforceIp::onRemoteIpBan, mutePolicy::changedElsewhere));
        ApplyRemoteJail applyJail = new ApplyRemoteJail(
                repository,
                jailNetwork.transfer(),
                sanctions,
                presence,
                new Notifier(kernel.messages(), kernel.messageSink()),
                clock);
        bus.registry().register(ModerationSync.jailListener(new ModerationSync.JailFrames() {
            @Override
            public void jailChanged(java.util.UUID frameId, java.util.UUID target, boolean jailed) {
                applyJail.onJailChanged(frameId, target, jailed);
            }

            @Override
            public void hopFailed(java.util.UUID frameId, java.util.UUID target, String targetName, String jail) {
                jailNetwork.alerts().failedOnPeer(frameId, target, targetName, jail);
            }
        }));
        RepositoryJailGate jailGate = new RepositoryJailGate(repository, clock, sanctions::isFrozen);
        gates.bindMute(mutePolicy);
        gates.bindJail(jailGate);
        ModerationHistoryMenu historyMenu =
                new ModerationHistoryMenu(menus, kernel.scheduler(), sanctionHistory, kernel.messages());
        historyMenu.register(menuBindings, dataFolder, kernel.log());
        ModerationJailedMenu jailedMenu = new ModerationJailedMenu(
                menus, kernel.scheduler(), services.unjail(), repository, kernel.playerLookup(), clock);
        jailedMenu.register(menuBindings, dataFolder, kernel.log());
        ModerationGuiViews guiViews = ModerationGuiViews.create(
                guiText,
                kernel.scheduler(),
                services,
                repository,
                kernel.playerLookup(),
                kernel.messages(),
                historyMenu,
                clock,
                guiLayouts,
                menus,
                menuBindings,
                dataFolder,
                kernel.log());
        DurationPickerView durationPicker = new DurationPickerView(
                menus, guiText, kernel.scheduler(), textInput, kernel.messages(), kernel.messageSink());
        PunishmentConfirmView confirmView = new PunishmentConfirmView(menus, kernel.scheduler(), textInput);
        confirmView.register(menuBindings, dataFolder, kernel.log());
        PunishmentGuiFlow guiFlow = new PunishmentGuiFlow(
                services, picker, durationPicker, confirmView, kernel.messages(), kernel.messageSink());
        com.uxplima.uxmessentials.moderation.application.port.JailLocator jailLocator =
                new com.uxplima.uxmessentials.moderation.adapter.outbound.BukkitJailLocator(settings, jailLocations);
        JailGuiViews jailGui = JailGuiViews.create(
                menus,
                menuBindings,
                guiText,
                kernel.scheduler(),
                services,
                sanctions,
                jailLocator,
                jailedMenu,
                picker,
                durationPicker,
                textInput,
                kernel.messages(),
                kernel.messageSink(),
                guiLayouts,
                dataFolder,
                kernel.log());
        java.util.List<CommandRegistration> commands = new java.util.ArrayList<>(ModerationCommands.all(
                services,
                kernel.messages(),
                kernel.messageSink(),
                kernel.scheduler(),
                settings.silentByDefault(),
                guiFlow,
                guiViews,
                picker,
                guiText,
                textInput,
                jailGui));
        commands.add(new ModerationGuiCommand(services, kernel.messages(), kernel.messageSink(), guiViews));
        MutedCommandPolicy mutedCommands = new MutedCommandPolicy(
                settings.mutedBlockedCommands(),
                settings.mutedAllowedCommands(),
                new BukkitCommandNames(plugin.getServer().getCommandMap()));
        return new Wired(
                commands,
                listeners(
                        services,
                        sanctions,
                        repository,
                        kernel,
                        settings,
                        commandSpyStore,
                        mutedCommands,
                        mutePolicy,
                        exemptionWatch,
                        clock),
                new JailServerAdoption(persistence, kernel, jailNetwork.recordedServer()),
                sanctions,
                commandSpyStore,
                mutePolicy,
                jailGate,
                services.freeze(),
                services.tempBan(),
                enforce,
                services.caseVariantCopies(),
                repository,
                sanctionHistory,
                clock,
                guiViews,
                mutedCommands,
                new ModerationApiWrites(
                        services.ban(),
                        services.tempBan(),
                        services.unban(),
                        services.mute(),
                        services.unmute(),
                        services.kick(),
                        services.warn(),
                        services.jail(),
                        services.unjail(),
                        services.lane()));
    }

    private static JailNetwork jailNetwork(
            Plugin plugin,
            KernelPorts kernel,
            Bus bus,
            ModerationRepository repository,
            JailLocationStore jailLocations,
            BukkitSanctions sanctions,
            CrossServerHops hops,
            boolean networked,
            NetworkPresence presence,
            Clock clock) {
        JailSync sync = networked ? ModerationSync.jailPublisher(bus.publisher()) : JailSync.NONE;
        SanctionBroadcast staff = new PermissionSanctionBroadcast(
                plugin.getServer(),
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                broadcastPrefix(kernel));
        JailHopAlerts alerts = new JailHopAlerts(staff, sync, clock);
        Optional<HopDepartures> departures = networked ? Optional.of(hops.departures(HopGate.OPEN)) : Optional.empty();
        JailTransfer transfer = new JailTransfer(
                repository,
                jailLocations,
                sanctions,
                sanctions,
                presence,
                departures,
                alerts,
                new Notifier(kernel.messages(), kernel.messageSink()),
                kernel.scheduler(),
                kernel.log(),
                clock);
        if (networked) {
            hops.register(
                    new JailHopResolver(repository, jailLocations, sanctions, alerts, transfer, hops.server(), clock));
        }
        Optional<String> recordedServer = networked && !NetworkConfig.isDefaultServerName(hops.server())
                ? Optional.of(hops.server())
                : Optional.empty();
        return new JailNetwork(sync, transfer, alerts, recordedServer);
    }

    private record JailNetwork(
            JailSync sync, JailTransfer transfer, JailHopAlerts alerts, Optional<String> recordedServer) {}

    private static ModerationServices assemble(
            Plugin plugin,
            AuditChannel auditChannel,
            KernelPorts kernel,
            ModerationSettings settings,
            ModerationRepository repository,
            JailLocationStore jailLocations,
            SanctionHistory sanctionHistory,
            SanctionHistoryRecorder history,
            BukkitSanctions sanctions,
            ModerationGuard guard,
            InMemoryCommandSpyStore commandSpyStore,
            SanctionSync sync,
            JailNetwork jailNetwork,
            NetworkFreeze freezes,
            IpHistoryStore ipHistory,
            IpTokens ipTokens,
            RelayAddresses relays,
            NetworkPresence presence,
            SeenVisibility seenVisibility,
            CaseVariantSanctions caseVariants,
            CaseCopies caseCopies,
            StoredPermissions stored,
            Clock clock) {
        IpAlts ipAlts = new IpAlts(ipHistory, ipTokens, relays);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        ModerationAudit audit = new DiscordPunishmentAudit(
                new LoggingModerationAudit(auditChannel.logger()), auditChannel.logger(), settings.discordNotify());
        CombinedJailDirectory jails = new CombinedJailDirectory(new ConfigJailDirectory(settings), jailLocations);
        settings.defaultJail().ifPresent(name -> warnIfNoSuchJail(kernel, jails, name));
        Sanctions sanctionPort = sanctions;
        CaseVariantCopies copies = new CaseVariantCopies(
                repository,
                caseCopies,
                notifier,
                history,
                sanctionPort,
                sync,
                jailNetwork.sync(),
                kernel.events(),
                audit,
                clock);
        Jail jail = new Jail(
                repository,
                jails,
                jailNetwork.transfer(),
                jailNetwork.sync(),
                guard,
                notifier,
                audit,
                kernel.events(),
                clock);
        Unjail unjail =
                new Unjail(repository, sanctionPort, jailNetwork.sync(), notifier, audit, kernel.events(), clock);
        SanctionBroadcast broadcast = new PermissionSanctionBroadcast(
                plugin.getServer(),
                kernel.scheduler(),
                kernel.messages(),
                kernel.messageSink(),
                broadcastPrefix(kernel));
        SanctionDurationLimit limit = new SanctionDurationLimit(lanePermissions(plugin, kernel));
        Mute mute =
                new Mute(repository, guard, notifier, audit, kernel.events(), history, limit, broadcast, sync, clock);
        TempBan tempBan = new TempBan(
                repository,
                sanctionPort,
                guard,
                notifier,
                audit,
                kernel.events(),
                history,
                limit,
                broadcast,
                sync,
                clock);
        Ban ban = new Ban(
                repository,
                sanctionPort,
                guard,
                notifier,
                audit,
                kernel.events(),
                history,
                limit,
                broadcast,
                sync,
                settings.addressStrictness(),
                ipHistory,
                clock);
        Kick kick = new Kick(sanctionPort, guard, notifier, audit, history, broadcast, presence, sync);
        Punish punish = new Punish(new ResolveTemplate(settings.templates()), ban, tempBan, notifier);
        WarnEscalator escalator = new WarnEscalator(settings.warnEscalation(), mute, tempBan, ban, kick, notifier);
        Unmute unmute = new Unmute(repository, notifier, audit, kernel.events(), history, sync, clock);
        Unban unban = new Unban(repository, notifier, audit, history, kernel.events(), clock);
        ClearWarns clearWarns = new ClearWarns(repository, notifier, audit);
        StaffRollback staffRollback =
                new StaffRollback(sanctionHistory, repository, unban, unmute, notifier, audit, clock);
        return new ModerationServices.Builder()
                .mute(mute)
                .unmute(unmute)
                .jail(jail)
                .unjail(unjail)
                .toggleJail(new ToggleJail(repository, jails, jail, unjail, notifier, settings.defaultJail()))
                .tempBan(tempBan)
                .ban(ban)
                .punish(punish)
                .unban(unban)
                .kick(kick)
                .kickAll(new KickAll(sanctionPort, guard, notifier, audit, history, kernel.scheduler(), kernel.log()))
                .warn(new IssueWarn(
                        repository, guard, notifier, audit, kernel.events(), history, broadcast, escalator, clock))
                .tempWarn(new TempWarn(
                        repository, guard, notifier, audit, kernel.events(), history, broadcast, escalator, clock))
                .reviewWarns(new ReviewWarns(repository, notifier, clock))
                .clearWarns(clearWarns)
                .sanctionSummary(new SanctionSummary(repository, notifier, clock))
                .listJails(new ListJails(jails, notifier))
                .listJailed(new ListJailed(repository, kernel.playerLookup(), notifier, clock))
                .setJail(new SetJail(
                        jailLocations, notifier, audit, kernel.events(), clock, jailNetwork.recordedServer()))
                .delJail(new DelJail(jailLocations, notifier, audit, kernel.events(), clock))
                .listBans(new ListBans(repository, kernel.playerLookup(), notifier, clock))
                .listMutes(new ListMutes(repository, kernel.playerLookup(), notifier, clock))
                .reviewBanHistory(new ReviewBanHistory(sanctionHistory, notifier))
                .reviewMuteHistory(new ReviewMuteHistory(sanctionHistory, notifier))
                .reviewSanctionHistory(new ReviewSanctionHistory(sanctionHistory, notifier))
                .reviewStaffHistory(new ReviewStaffHistory(sanctionHistory, kernel.playerLookup(), notifier))
                .reviewPunishmentStats(
                        new ReviewPunishmentStats(sanctionHistory, new PunishmentStats(), notifier, clock))
                .checkBan(new CheckBan(repository, notifier, clock))
                .checkMute(new CheckMute(repository, notifier, clock))
                .banIp(new BanIp(
                        repository,
                        sanctionPort,
                        guard,
                        sync,
                        ipAlts,
                        notifier,
                        audit,
                        kernel.events(),
                        history,
                        clock))
                .tempBanIp(new TempBanIp(
                        repository,
                        sanctionPort,
                        guard,
                        sync,
                        ipAlts,
                        notifier,
                        audit,
                        kernel.events(),
                        history,
                        clock))
                .unbanIp(new UnbanIp(repository, notifier, audit, history))
                .freeze(new Freeze(freezes, guard, notifier, audit, presence))
                .seen(new Seen(
                        repository,
                        ipAlts,
                        kernel.playerLookup(),
                        notifier,
                        settings.censorIpAddresses(),
                        clock,
                        presence,
                        seenVisibility))
                .listAlts(new ListAlts(ipHistory, kernel.playerLookup(), notifier))
                .commandSpy(new CommandSpy(commandSpyStore, notifier))
                .staffRollback(staffRollback)
                .jailCountdown(new JailCountdown(
                        repository, sanctionPort, jailNetwork.transfer(), audit, kernel.events(), clock))
                .loginEnforcement(new LoginEnforcement(
                        repository,
                        ipAlts,
                        notifier,
                        audit,
                        clock,
                        caseVariants,
                        copies::carryOver,
                        settings.refuseNameCaseVariants()))
                .caseVariantCopies(copies)
                .lockdown(new Lockdown(repository, notifier, broadcast, audit))
                .repository(repository)
                .players(kernel.playerLookup())
                .targets(new PlayerLookupTargetResolver(presence, kernel.playerLookup()))
                .lane(new StorageLane(
                        kernel.scheduler(),
                        notifier,
                        kernel.permissions(),
                        stored,
                        kernel.playerLookup(),
                        kernel.log()))
                .build();
    }

    private static StoredPermissions storedPermissions(
            Plugin plugin,
            KernelPorts kernel,
            Bus bus,
            boolean networked,
            NetworkPresence presence,
            StoredPermissions recorded) {
        Optional<BusPermissionReads> reads = Optional.empty();
        if (networked) {
            BusPermissionReads busReads = new BusPermissionReads(
                    bus.publisher(), kernel.permissions(), kernel.playerLookup(), kernel.scheduler(), kernel.log());
            bus.registry().register(busReads);
            reads = Optional.of(busReads);
        }
        return ServerStoredPermissions.of(
                plugin.getServer(), kernel.scheduler(), presence, kernel.log(), reads, Optional.of(recorded));
    }

    private static Permissions lanePermissions(Plugin plugin, KernelPorts kernel) {
        return new LanePermissions(kernel.permissions(), plugin.getServer()::isPrimaryThread, kernel.log());
    }

    private static void warnIfNoSuchJail(KernelPorts kernel, CombinedJailDirectory jails, String name) {
        kernel.scheduler().async(() -> {
            try {
                if (!jails.exists(name)) {
                    kernel.log()
                            .warn(
                                    "moderation config.conf: default-jail \"{}\" is neither a config jail nor a /setjail"
                                            + " jail, so /togglejail without a jail name refuses. Set it to a name /jails"
                                            + " lists, or leave it empty.",
                                    name);
                }
            } catch (RuntimeException unreadable) {
                kernel.log().error("event=default_jail_check_failed jail=" + name, unreadable);
            }
        });
    }

    private static List<Listener> listeners(
            ModerationServices services,
            BukkitSanctions sanctions,
            ModerationRepository repository,
            KernelPorts kernel,
            ModerationSettings settings,
            InMemoryCommandSpyStore commandSpyStore,
            MutedCommandPolicy mutedCommands,
            OnlineMutes mutes,
            ExemptionWatch exemptionWatch,
            Clock clock) {
        ModerationGuard live = new ModerationGuard(kernel.permissions());
        return List.of(
                new OnlineMutesListener(mutes),
                new ModerationLoginListener(new LoginGate(
                        services.loginEnforcement(),
                        services.lane(),
                        new Notifier(kernel.messages(), kernel.messageSink()),
                        kernel.log(),
                        clock)),
                new ModerationJoinListener(
                        new ModerationSessions(repository, services.jailCountdown(), services.lane(), clock)),
                new FreezeMoveListener(
                        sanctions::isFrozen,
                        kernel.messages(),
                        kernel.messageSink(),
                        clock,
                        settings.freezeNoticeInterval()),
                new MutedCommandListener(mutes, mutedCommands, live, kernel.messages(), kernel.messageSink()),
                new MutedCommandNamesRefresh(mutedCommands),
                mutedChat(mutes, kernel.permissions(), kernel.messages(), kernel.messageSink()),
                new CommandSpyListener(commandSpyStore, kernel.messages(), kernel.messageSink()),
                exemptionWatch);
    }

    static MutedChatListener mutedChat(OnlineMutes mutes, Permissions live, Messages messages, MessageSink sink) {
        return new MutedChatListener(mutes.fresh(), mutes, new ModerationGuard(live)::isExempt, messages, sink);
    }

    private static String broadcastPrefix(KernelPorts kernel) {
        return kernel.messages().resolve(BROADCAST_PREFIX_VIEWER, () -> "prefix", java.util.Map.of());
    }

    public record GateSinks(
            java.util.function.Consumer<com.uxplima.uxmessentials.messaging.application.port.MutePolicy> bindMute,
            java.util.function.Consumer<com.uxplima.uxmessentials.teleport.application.port.JailGate> bindJail) {

        public GateSinks {
            Objects.requireNonNull(bindMute, "bindMute");
            Objects.requireNonNull(bindJail, "bindJail");
        }

        void bindMute(com.uxplima.uxmessentials.messaging.application.port.MutePolicy policy) {
            bindMute.accept(policy);
        }

        void bindJail(com.uxplima.uxmessentials.teleport.application.port.JailGate gate) {
            bindJail.accept(gate);
        }
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            Runnable jailServerAdoption,
            BukkitSanctions sanctions,
            InMemoryCommandSpyStore commandSpyStore,
            OnlineMutes mutePolicy,
            RepositoryJailGate jailGate,
            Freeze freeze,
            TempBan tempBan,
            EnforceRemoteBan bans,
            CaseVariantCopies copies,
            ModerationRepository repository,
            SanctionHistory sanctionHistory,
            Clock clock,
            ModerationGuiViews guiViews,
            MutedCommandPolicy mutedCommands,
            ModerationApiWrites apiWrites) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(jailServerAdoption, "jailServerAdoption");
            Objects.requireNonNull(sanctions, "sanctions");
            Objects.requireNonNull(commandSpyStore, "commandSpyStore");
            Objects.requireNonNull(mutePolicy, "mutePolicy");
            Objects.requireNonNull(jailGate, "jailGate");
            Objects.requireNonNull(freeze, "freeze");
            Objects.requireNonNull(tempBan, "tempBan");
            Objects.requireNonNull(bans, "bans");
            Objects.requireNonNull(copies, "copies");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(sanctionHistory, "sanctionHistory");
            Objects.requireNonNull(clock, "clock");
            Objects.requireNonNull(guiViews, "guiViews");
            Objects.requireNonNull(mutedCommands, "mutedCommands");
            Objects.requireNonNull(apiWrites, "apiWrites");
        }

        public void stop() {
            sanctions.clear();
            commandSpyStore.clear();
        }
    }
}
