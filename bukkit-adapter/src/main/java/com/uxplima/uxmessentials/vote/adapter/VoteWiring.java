package com.uxplima.uxmessentials.vote.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.ObjLongConsumer;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.vote.CachedVoteRepository;
import com.uxplima.uxmessentials.persistence.vote.VoteRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.VoteSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.adapter.inbound.command.VoteCommand;
import com.uxplima.uxmessentials.vote.adapter.inbound.command.VotePartyCommand;
import com.uxplima.uxmessentials.vote.adapter.inbound.gui.VoteSitesMenu;
import com.uxplima.uxmessentials.vote.adapter.inbound.listener.ParkedVoteJoinListener;
import com.uxplima.uxmessentials.vote.adapter.inbound.listener.VoteJoinListener;
import com.uxplima.uxmessentials.vote.adapter.inbound.listener.VotifierListener;
import com.uxplima.uxmessentials.vote.adapter.outbound.BoardCountingVotes;
import com.uxplima.uxmessentials.vote.adapter.outbound.BukkitRewardApplier;
import com.uxplima.uxmessentials.vote.adapter.outbound.BukkitRewardDispatcher;
import com.uxplima.uxmessentials.vote.adapter.outbound.BukkitVoteAudience;
import com.uxplima.uxmessentials.vote.adapter.outbound.BukkitVoteBroadcaster;
import com.uxplima.uxmessentials.vote.adapter.outbound.BukkitVoteContext;
import com.uxplima.uxmessentials.vote.adapter.outbound.InMemoryBroadcastThrottle;
import com.uxplima.uxmessentials.vote.adapter.outbound.PdcBroadcastVisibility;
import com.uxplima.uxmessentials.vote.adapter.outbound.PdcReminderPreferences;
import com.uxplima.uxmessentials.vote.adapter.outbound.VoteDiscordNotifier;
import com.uxplima.uxmessentials.vote.adapter.outbound.VoteDiscordSettings;
import com.uxplima.uxmessentials.vote.adapter.outbound.api.VoteApiWrites;
import com.uxplima.uxmessentials.vote.application.AddPartyCount;
import com.uxplima.uxmessentials.vote.application.ApplyQueuedRewards;
import com.uxplima.uxmessentials.vote.application.BindParkedVotes;
import com.uxplima.uxmessentials.vote.application.BroadcastSettings;
import com.uxplima.uxmessentials.vote.application.ForceParty;
import com.uxplima.uxmessentials.vote.application.GiveVote;
import com.uxplima.uxmessentials.vote.application.HandleVote;
import com.uxplima.uxmessentials.vote.application.PartyConfig;
import com.uxplima.uxmessentials.vote.application.PayRemoteVote;
import com.uxplima.uxmessentials.vote.application.ReceiveNamedVote;
import com.uxplima.uxmessentials.vote.application.ResetVoterTotals;
import com.uxplima.uxmessentials.vote.application.RewardEngine;
import com.uxplima.uxmessentials.vote.application.RewardNetworkParty;
import com.uxplima.uxmessentials.vote.application.SetPartyCount;
import com.uxplima.uxmessentials.vote.application.ShowLastVote;
import com.uxplima.uxmessentials.vote.application.ShowNextVote;
import com.uxplima.uxmessentials.vote.application.ShowVoteStreak;
import com.uxplima.uxmessentials.vote.application.ShowVoteTotals;
import com.uxplima.uxmessentials.vote.application.TopVoters;
import com.uxplima.uxmessentials.vote.application.VoteLinks;
import com.uxplima.uxmessentials.vote.application.VotePartyStatus;
import com.uxplima.uxmessentials.vote.application.VoteReminderEligibility;
import com.uxplima.uxmessentials.vote.application.port.BroadcastThrottle;
import com.uxplima.uxmessentials.vote.application.port.BroadcastVisibility;
import com.uxplima.uxmessentials.vote.application.port.ParkedVotes;
import com.uxplima.uxmessentials.vote.application.port.RemoteVoter;
import com.uxplima.uxmessentials.vote.application.port.RewardApplier;
import com.uxplima.uxmessentials.vote.application.port.VoteAudience;
import com.uxplima.uxmessentials.vote.application.port.VoteBroadcaster;
import com.uxplima.uxmessentials.vote.application.port.VoteContext;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.PartyResetSchedule;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.VoteSiteCatalog;
import com.uxplima.uxmessentials.vote.domain.VoterNameRules;
import com.uxplima.uxmessentials.vote.domain.event.VotePartyTriggered;
import com.uxplima.uxmessentials.vote.domain.reward.RewardCatalog;
import com.uxplima.uxmessentials.vote.domain.reward.RewardSpec;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VoteWiring {

    private static final int DEFAULT_THRESHOLD = 25;

    private static final String VOTE_GUI_PERMISSION = EconomyPermissions.VOTE_USE;

    private VoteWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            InProcessDomainEventPublisher events,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            ObjLongConsumer<UUID> board,
            boolean bothCarriers,
            NetworkPresence presence,
            BedrockDetector bedrock) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(bedrock, "bedrock");
        KernelPorts kernel = ctx.kernel();
        CachedVoteRepository cachedRepository = VoteRepositories.cachedConcrete(persistence, kernel.log());
        VoteRepository repository =
                new BoardCountingVotes(VoteSync.repository(cachedRepository, bus.publisher()), board);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        BukkitRewardDispatcher dispatcher =
                new BukkitRewardDispatcher(kernel.scheduler(), new BukkitClickCommandRunner(), kernel.log());
        VoteAudience audience = new BukkitVoteAudience(kernel.scheduler());
        int offlineLimit = Math.max(0, ctx.config().getInt("offline-vote-limit", 0));
        RewardApplier applier =
                new BukkitRewardApplier(repository, dispatcher, kernel.scheduler(), offlineLimit, kernel.log());
        VoteContext context = new BukkitVoteContext(
                kernel.permissions(),
                kernel.playerLookup(),
                presence,
                OwningThreadReads.onServer(kernel.scheduler(), plugin, kernel.log()));
        Set<String> disabledWorlds = Set.copyOf(ctx.config().getStringList("reward.disabled-worlds", List.of()));
        RewardEngine engine = new RewardEngine(loadCatalog(plugin, kernel), disabledWorlds);
        VoterNameRules nameRules = loadNameRules(ctx.config(), kernel);
        PartyConfig party = partyConfig(ctx.config());
        int streakGraceDays = Math.max(0, ctx.config().getInt("streak.grace-days", 0));
        List<String> voteLinks = ctx.config().getStringList("vote-links", List.of());
        VoteSiteCatalog siteCatalog = loadSiteCatalog(plugin, kernel);
        PdcReminderPreferences reminderPrefs = new PdcReminderPreferences(plugin);

        BroadcastSettingsLoader.Loaded broadcastConfig = loadBroadcastSettings(plugin, kernel);
        BroadcastVisibility broadcastVisibility = new PdcBroadcastVisibility(plugin);
        BroadcastThrottle broadcastThrottle = new InMemoryBroadcastThrottle();
        VoteBroadcaster broadcaster = new BukkitVoteBroadcaster(
                kernel.scheduler(), kernel.messages(), broadcastVisibility, broadcastConfig.display());

        VoteSitesMenu.GuiConfig guiCfg = loadGuiConfig(ctx.config());
        VoteSitesMenu sitesGuiView = new VoteSitesMenu(menus, kernel.messages(), siteCatalog, repository, guiCfg);
        sitesGuiView.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        if (guiCfg.enabled()) {
            guiRegistry.register(new ManagementGuiEntry(
                    "vote",
                    VoteMessageKey.VOTE_GUI_TITLE,
                    Material.EMERALD,
                    VOTE_GUI_PERMISSION,
                    (player, viewer) -> sitesGuiView.open(player)));
        }

        VoteServices services = assemble(
                kernel,
                repository,
                applier,
                context,
                engine,
                audience,
                notifier,
                broadcaster,
                broadcastConfig.settings(),
                broadcastThrottle,
                broadcastVisibility,
                party,
                VoteSync.remoteVoter(bus.publisher(), kernel.log(), Clock.systemUTC(), bothCarriers),
                streakGraceDays,
                voteLinks,
                siteCatalog,
                reminderPrefs,
                sitesGuiView);

        @Nullable Sound sound = BukkitRegistryKeys.resolveSound(ctx.config().getString("voteparty.sound", ""));
        String particle = ctx.config().getString("voteparty.particle", "").strip();
        Consumer<DomainEvent> partyEffects = buildPartyEffectsHandler(sound, particle, kernel);
        events.subscribe(partyEffects);

        Set<BroadcastChannel> broadcastChannels = broadcastConfig.settings().channels();
        RewardNetworkParty networkRewards = new RewardNetworkParty(applier, audience, party);
        bus.registry()
                .register(VoteSync.listener(
                        cachedRepository::invalidate,
                        broadcaster,
                        broadcastChannels,
                        networkRewards,
                        bothCarriers ? Clock.systemUTC().instant() : Instant.MIN));
        bus.registry().registerResync(cachedRepository::reloadCount);
        Consumer<DomainEvent> partyPublisher =
                VoteSync.partyPublisher(bus.publisher(), Clock.systemUTC(), bothCarriers);
        events.subscribe(partyPublisher);

        boolean remindersEnabled = ctx.config().getBoolean("reminders.enabled", false);
        int intervalMinutes = ctx.config().getInt("reminders.interval-minutes", 0);
        @Nullable AutoCloseable reminderTask = null;
        if (remindersEnabled && intervalMinutes > 0) {
            VoteReminderEligibility eligibility = new VoteReminderEligibility(repository, siteCatalog);
            Duration period = Duration.ofMinutes(intervalMinutes);
            reminderTask = kernel.scheduler()
                    .repeatGlobal(
                            () -> sendIntervalReminders(kernel.scheduler(), eligibility, reminderPrefs, notifier),
                            period,
                            period);
        }

        VoteDiscordSettings discordSettings = VoteDiscordSettings.fromConfig(ctx.config());
        Discord discord = wireDiscord(discordSettings, kernel, repository, events);

        boolean autoClaim = ctx.config().getBoolean("claim.auto", true);
        if (autoClaim) {
            PayRemoteVote payRemote = new PayRemoteVote(services.applyQueuedRewards(), kernel.events());
            bus.registry()
                    .register(VoteSync.queuedListener(
                            payRemote::pay,
                            kernel.playerLookup(),
                            presence,
                            kernel.scheduler(),
                            bothCarriers ? Clock.systemUTC().instant() : Instant.MIN));
        }
        boolean loginNag = ctx.config().getBoolean("reminders.login", true);
        int loginDelaySecs = Math.max(0, ctx.config().getInt("reminders.login-delay-seconds", 5));
        VoteJoinListener joinListener;
        if (remindersEnabled && loginNag) {
            VoteReminderEligibility eligibility = new VoteReminderEligibility(repository, siteCatalog);
            joinListener = new VoteJoinListener(
                    services.applyQueuedRewards(),
                    repository,
                    kernel.scheduler(),
                    autoClaim,
                    true,
                    Duration.ofSeconds(loginDelaySecs),
                    eligibility,
                    reminderPrefs,
                    notifier);
        } else {
            joinListener = new VoteJoinListener(
                    services.applyQueuedRewards(),
                    repository,
                    kernel.scheduler(),
                    autoClaim,
                    false,
                    Duration.ZERO,
                    null,
                    null,
                    null);
        }

        ParkedVotes parked = VoteRepositories.parked(persistence);
        ReceiveNamedVote receive =
                new ReceiveNamedVote(kernel.playerLookup(), parked, bedrock::namePrefix, services.handleVote()::handle);
        VotifierListener votifier = new VotifierListener(plugin, services, receive, nameRules, kernel.log());
        ParkedVoteJoinListener parkedJoin = new ParkedVoteJoinListener(
                new BindParkedVotes(parked, services.handleVote()::handle), bedrock, kernel.scheduler(), kernel.log());
        List<CommandRegistration> commands = List.of(
                new VoteCommand(services, () -> ListDisplayMode.from(ctx.config())), new VotePartyCommand(services));
        List<Listener> listeners = List.of(votifier, joinListener, parkedJoin);
        return new Wired(
                commands,
                listeners,
                votifier,
                repository,
                party.baseThreshold(),
                events,
                partyEffects,
                partyPublisher,
                reminderTask,
                discord.notifier(),
                discord.topVoterTask(),
                VoteApiWrites.of(services));
    }

    static Discord wireDiscord(
            VoteDiscordSettings settings,
            KernelPorts kernel,
            VoteRepository repository,
            InProcessDomainEventPublisher events) {
        if (!settings.enabled()) {
            return new Discord(null, null);
        }
        VoteDiscordNotifier notifier = new VoteDiscordNotifier(settings, kernel.log());
        if (!notifier.active()) {
            return new Discord(null, null);
        }
        events.subscribe(notifier);
        kernel.log().info("Vote Discord notifications are enabled.");
        @Nullable AutoCloseable topVoterTask = scheduleDiscordTopVoter(kernel, repository, notifier, settings);
        return new Discord(notifier, topVoterTask);
    }

    record Discord(
            @Nullable VoteDiscordNotifier notifier,
            @Nullable AutoCloseable topVoterTask) {}

    private static @Nullable AutoCloseable scheduleDiscordTopVoter(
            KernelPorts kernel, VoteRepository repository, VoteDiscordNotifier notifier, VoteDiscordSettings settings) {
        VoteDiscordSettings.TopVoter topVoter = settings.topVoter();
        if (!topVoter.enabled()) {
            return null;
        }
        Duration period = Duration.ofMinutes(topVoter.intervalMinutes());
        return kernel.scheduler()
                .repeatGlobal(() -> postDiscordTopVoter(kernel, repository, notifier, topVoter), period, period);
    }

    private static void postDiscordTopVoter(
            KernelPorts kernel,
            VoteRepository repository,
            VoteDiscordNotifier notifier,
            VoteDiscordSettings.TopVoter topVoter) {
        kernel.scheduler().async(() -> {
            List<com.uxplima.uxmessentials.vote.application.port.VoteRanking> rankings =
                    repository.topVoters(topVoter.period(), topVoter.limit());
            notifier.postTopVoter(
                    rankings,
                    uuid -> kernel.playerLookup()
                            .findByUuid(uuid)
                            .map(PlayerRef::name)
                            .orElse(uuid.toString().toLowerCase(java.util.Locale.ROOT)));
        });
    }

    private static void sendIntervalReminders(
            Scheduler scheduler,
            VoteReminderEligibility eligibility,
            PdcReminderPreferences reminderPrefs,
            Notifier notifier) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            PlayerRef who = new PlayerRef(online.getUniqueId(), online.getName());
            remindIfEligible(scheduler, eligibility, reminderPrefs, notifier, who);
        }
    }

    private static void remindIfEligible(
            Scheduler scheduler,
            VoteReminderEligibility eligibility,
            PdcReminderPreferences reminderPrefs,
            Notifier notifier,
            PlayerRef who) {
        scheduler.async(() -> {
            if (!eligibility.canVoteSomewhere(who, java.time.Instant.now())) {
                return;
            }
            scheduler.onEntity(who, () -> {
                if (Bukkit.getPlayer(who.uuid()) == null) {
                    return;
                }
                if (reminderPrefs.wantsReminders(who)) {
                    notifier.send(who, VoteMessageKey.VOTE_REMINDER);
                }
            });
        });
    }

    private static VoteServices assemble(
            KernelPorts kernel,
            VoteRepository repository,
            RewardApplier applier,
            VoteContext context,
            RewardEngine engine,
            VoteAudience audience,
            Notifier notifier,
            VoteBroadcaster broadcaster,
            BroadcastSettings broadcastSettings,
            BroadcastThrottle broadcastThrottle,
            BroadcastVisibility broadcastVisibility,
            PartyConfig party,
            RemoteVoter remote,
            int streakGraceDays,
            List<String> voteLinks,
            VoteSiteCatalog siteCatalog,
            PdcReminderPreferences reminderPrefs,
            VoteSitesMenu sitesGuiView) {
        Set<BroadcastChannel> channels = broadcastSettings.channels();
        HandleVote handleVote = new HandleVote(
                repository,
                engine,
                applier,
                context,
                audience,
                broadcastSettings,
                broadcaster,
                broadcastThrottle,
                kernel.events(),
                party,
                remote,
                streakGraceDays,
                ZoneId.systemDefault());
        ApplyQueuedRewards applyQueuedRewards = new ApplyQueuedRewards(
                repository,
                new BukkitRewardDispatcher(kernel.scheduler(), new BukkitClickCommandRunner(), kernel.log()));
        VoteLinks links = new VoteLinks(voteLinks, notifier);
        VotePartyStatus status = new VotePartyStatus(repository, notifier, party.baseThreshold());
        ShowVoteTotals showVoteTotals = new ShowVoteTotals(repository, notifier);
        ShowVoteStreak showVoteStreak = new ShowVoteStreak(repository, notifier);
        TopVoters topVoters = new TopVoters(repository, notifier, 10);
        ShowNextVote showNextVote = new ShowNextVote(repository, siteCatalog, notifier);
        ShowLastVote showLastVote = new ShowLastVote(repository, siteCatalog, notifier);
        VoteReminderEligibility reminderEligibility = new VoteReminderEligibility(repository, siteCatalog);
        ForceParty forceParty =
                new ForceParty(repository, applier, audience, notifier, broadcaster, channels, kernel.events(), party);
        SetPartyCount setPartyCount = new SetPartyCount(repository, notifier);
        AddPartyCount addPartyCount = new AddPartyCount(
                repository, applier, audience, notifier, broadcaster, channels, kernel.events(), party);
        GiveVote giveVote = new GiveVote(handleVote, notifier);
        ResetVoterTotals resetVoterTotals = new ResetVoterTotals(repository, notifier);
        return new VoteServices(
                handleVote,
                applyQueuedRewards,
                links,
                sitesGuiView,
                status,
                showVoteTotals,
                showVoteStreak,
                topVoters,
                showNextVote,
                showLastVote,
                reminderEligibility,
                reminderPrefs,
                broadcastVisibility,
                forceParty,
                setPartyCount,
                addPartyCount,
                giveVote,
                resetVoterTotals,
                kernel.playerLookup(),
                kernel.scheduler(),
                kernel.messages());
    }

    private static RewardCatalog loadCatalog(Plugin plugin, KernelPorts kernel) {
        Path moduleConfig = moduleConfigPath(plugin);
        return RewardCatalogLoader.loadFrom(moduleConfig, kernel.log());
    }

    private static VoteSiteCatalog loadSiteCatalog(Plugin plugin, KernelPorts kernel) {
        Path moduleConfig = moduleConfigPath(plugin);
        return VoteSiteCatalogLoader.loadFrom(moduleConfig, kernel.log());
    }

    private static BroadcastSettingsLoader.Loaded loadBroadcastSettings(Plugin plugin, KernelPorts kernel) {
        Path moduleConfig = moduleConfigPath(plugin);
        return BroadcastSettingsLoader.loadFrom(moduleConfig, kernel.log());
    }

    private static Path moduleConfigPath(Plugin plugin) {
        return plugin.getDataFolder()
                .toPath()
                .resolve("modules")
                .resolve("vote")
                .resolve("config.conf");
    }

    private static VoterNameRules loadNameRules(ConfigStore config, KernelPorts kernel) {
        int maxLength = Math.max(1, config.getInt("name-validation.max-length", 16));
        String pattern = config.getString("name-validation.pattern", "").strip();
        VoterNameRules rules = VoterNameRules.of(maxLength, pattern);
        if (!pattern.isBlank() && rules.pattern().isEmpty()) {
            kernel.log().warn("event=vote_name_pattern_invalid pattern={}", pattern);
        }
        return rules;
    }

    private static VoteSitesMenu.GuiConfig loadGuiConfig(ConfigStore config) {
        boolean enabled = !"chat"
                .equalsIgnoreCase(config.getString("gui.list-display", "gui").strip());
        Material votable = VoteSitesMenu.GuiConfig.parseMaterial(
                config.getString("gui.votable-material", "PAPER"), Material.PAPER);
        Material cooldown = VoteSitesMenu.GuiConfig.parseMaterial(
                config.getString("gui.cooldown-material", "CLOCK"), Material.CLOCK);
        return new VoteSitesMenu.GuiConfig(enabled, votable, cooldown);
    }

    private static PartyConfig partyConfig(ConfigStore config) {
        RewardSpec reward = loadPartyRewardSpec(config);
        int threshold = Math.max(1, config.getInt("voteparty.threshold", DEFAULT_THRESHOLD));
        boolean onlyVoters = config.getBoolean("voteparty.only-voters", false);
        int escalateBy = Math.max(0, config.getInt("voteparty.escalate-by", 0));
        PartyResetSchedule resetSchedule = parseResetSchedule(config.getString("voteparty.reset", "none"));
        List<Integer> announceAt = parseAnnounceAt(config.getStringList("voteparty.announce-at", List.of()));
        boolean networkRewards = config.getBoolean("voteparty.network-rewards", true);
        return new PartyConfig(reward, threshold, onlyVoters, escalateBy, resetSchedule, announceAt, networkRewards);
    }

    private static RewardSpec loadPartyRewardSpec(ConfigStore config) {
        List<String> legacyCommands = config.getStringList("voteparty.rewards", List.of());
        if (legacyCommands.isEmpty()) {
            return new RewardSpec(
                    100, java.util.Optional.empty(), List.of(), List.of(), List.of(), List.of(), java.util.Set.of());
        }
        return new RewardSpec(
                100, java.util.Optional.empty(), legacyCommands, List.of(), List.of(), List.of(), java.util.Set.of());
    }

    private static PartyResetSchedule parseResetSchedule(String raw) {
        return switch (raw.toLowerCase(java.util.Locale.ROOT).strip()) {
            case "daily" -> PartyResetSchedule.DAILY;
            case "weekly" -> PartyResetSchedule.WEEKLY;
            default -> PartyResetSchedule.NONE;
        };
    }

    private static List<Integer> parseAnnounceAt(List<String> raw) {
        List<Integer> result = new java.util.ArrayList<>();
        for (String s : raw) {
            try {
                result.add(Integer.parseInt(s.strip()));
            } catch (NumberFormatException ignored) {
                // ignored
            }
        }
        return List.copyOf(result);
    }

    private static Consumer<DomainEvent> buildPartyEffectsHandler(
            @Nullable Sound sound, String particle, KernelPorts kernel) {
        return event -> {
            if (!(event instanceof VotePartyTriggered)) {
                return;
            }
            if (sound == null && particle.isEmpty()) {
                return;
            }
            kernel.scheduler().onGlobal(() -> {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    Sound s = sound;
                    kernel.scheduler()
                            .onEntity(
                                    new com.uxplima.uxmessentials.shared.domain.PlayerRef(
                                            online.getUniqueId(), online.getName()),
                                    () -> {
                                        @Nullable Location loc = online.getLocation();
                                        if (loc == null) {
                                            return;
                                        }
                                        if (s != null) {
                                            online.playSound(loc, s, 1.0f, 1.0f);
                                        }
                                        BukkitRegistryKeys.readParticle(particle, loc)
                                                .ifPresent(read -> online.spawnParticle(
                                                        read.particle(), loc, 30, 0.5, 0.5, 0.5, 0.1, read.data()));
                                    });
                }
            });
        };
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            VotifierListener votifier,
            VoteRepository repository,
            int partyThreshold,
            InProcessDomainEventPublisher eventBus,
            Consumer<DomainEvent> partyEffects,
            Consumer<DomainEvent> partyPublisher,
            @Nullable AutoCloseable reminderTask,
            @Nullable VoteDiscordNotifier discordNotifier,
            @Nullable AutoCloseable discordTopVoterTask,
            VoteApiWrites apiWrites) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(votifier, "votifier");
            Objects.requireNonNull(repository, "repository");
            if (partyThreshold < 1) {
                throw new IllegalArgumentException("partyThreshold must be at least one: " + partyThreshold);
            }
            Objects.requireNonNull(eventBus, "eventBus");
            Objects.requireNonNull(partyEffects, "partyEffects");
            Objects.requireNonNull(partyPublisher, "partyPublisher");
            Objects.requireNonNull(apiWrites, "apiWrites");
        }

        public void startBackgroundWork() {
            votifier.registerIfPresent();
        }

        public void stop() {
            votifier.unregister();
            eventBus.unsubscribe(partyEffects);
            eventBus.unsubscribe(partyPublisher);
            if (discordNotifier != null) {
                eventBus.unsubscribe(discordNotifier);
            }
            closeQuietly(reminderTask);
            closeQuietly(discordTopVoterTask);
        }

        private static void closeQuietly(@Nullable AutoCloseable task) {
            if (task == null) {
                return;
            }
            try {
                task.close();
            } catch (Exception ignored) {
                // ignored
            }
        }
    }
}
