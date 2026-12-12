package com.uxplima.uxmessentials.bootstrap.di;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.uxmessentials.api.action.UxmEconomyActions;
import com.uxplima.uxmessentials.api.action.UxmHomeActions;
import com.uxplima.uxmessentials.api.action.UxmInvRollbackActions;
import com.uxplima.uxmessentials.api.action.UxmKitActions;
import com.uxplima.uxmessentials.api.action.UxmRanksActions;
import com.uxplima.uxmessentials.api.action.UxmSecurityActions;
import com.uxplima.uxmessentials.api.action.UxmWarpActions;
import com.uxplima.uxmessentials.api.audit.AuditFeed;
import com.uxplima.uxmessentials.api.bukkit.UxmApiHolder;
import com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi;
import com.uxplima.uxmessentials.api.query.UxmEconomyQuery;
import com.uxplima.uxmessentials.api.query.UxmHomesQuery;
import com.uxplima.uxmessentials.api.query.UxmInvRollbackQuery;
import com.uxplima.uxmessentials.api.query.UxmKitsQuery;
import com.uxplima.uxmessentials.api.query.UxmMessagingQuery;
import com.uxplima.uxmessentials.api.query.UxmModerationQuery;
import com.uxplima.uxmessentials.api.query.UxmPlayerStateQuery;
import com.uxplima.uxmessentials.api.query.UxmPlayerWarpsQuery;
import com.uxplima.uxmessentials.api.query.UxmPlaytimeQuery;
import com.uxplima.uxmessentials.api.query.UxmPresenceQuery;
import com.uxplima.uxmessentials.api.query.UxmRanksQuery;
import com.uxplima.uxmessentials.api.query.UxmRegionsQuery;
import com.uxplima.uxmessentials.api.query.UxmSecurityQuery;
import com.uxplima.uxmessentials.api.query.UxmSkinQuery;
import com.uxplima.uxmessentials.api.query.UxmTeleportQuery;
import com.uxplima.uxmessentials.api.query.UxmTradeQuery;
import com.uxplima.uxmessentials.api.query.UxmVanishQuery;
import com.uxplima.uxmessentials.api.query.UxmVaultsQuery;
import com.uxplima.uxmessentials.api.query.UxmVoteQuery;
import com.uxplima.uxmessentials.api.query.UxmWarpsQuery;
import com.uxplima.uxmessentials.api.query.UxmWorldsQuery;
import com.uxplima.uxmessentials.bootstrap.CommandAliasDefaults;
import com.uxplima.uxmessentials.bootstrap.FamilyCommandWords;
import com.uxplima.uxmessentials.bootstrap.command.BackupCommand;
import com.uxplima.uxmessentials.bootstrap.command.GuiSubcommand;
import com.uxplima.uxmessentials.bootstrap.command.HelpCommand;
import com.uxplima.uxmessentials.bootstrap.command.LangCommand;
import com.uxplima.uxmessentials.bootstrap.command.MigrationImportNode;
import com.uxplima.uxmessentials.bootstrap.command.PermissionsSubcommand;
import com.uxplima.uxmessentials.bootstrap.command.PlaceholdersSubcommand;
import com.uxplima.uxmessentials.bootstrap.command.UxmessCommand;
import com.uxplima.uxmessentials.bootstrap.health.BusTransportHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.ClusterPeersHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.CommandConflictHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.DatabaseHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.EconomyProviderHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.MenuFilesHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.ModuleCountHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.PlaceholderExpansionHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.SchedulerHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.ServerNameHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.SoftDependencyHealthCheck;
import com.uxplima.uxmessentials.bootstrap.health.UpdateHealthCheck;
import com.uxplima.uxmessentials.commandcontrol.adapter.CommandControlWiring;
import com.uxplima.uxmessentials.commandcontrol.adapter.outbound.RulesCommandControlPlaceholders;
import com.uxplima.uxmessentials.communication.adapter.CommunicationWiring;
import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSources;
import com.uxplima.uxmessentials.communication.application.port.AnnouncementStore;
import com.uxplima.uxmessentials.customcommands.adapter.CustomCommandsWiring;
import com.uxplima.uxmessentials.custommenus.adapter.CustomMenusWiring;
import com.uxplima.uxmessentials.economy.adapter.EconomyWiring;
import com.uxplima.uxmessentials.economy.adapter.outbound.BaltopSnapshots;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderRankEconomy;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderSurvivalSales;
import com.uxplima.uxmessentials.economy.adapter.outbound.ProviderTradeEconomy;
import com.uxplima.uxmessentials.economy.adapter.outbound.api.EconomyQueries;
import com.uxplima.uxmessentials.economy.application.BalTop;
import com.uxplima.uxmessentials.economy.application.MoneyFormat;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.guard.adapter.GuardWiring;
import com.uxplima.uxmessentials.guard.adapter.outbound.GuardQueries;
import com.uxplima.uxmessentials.guard.adapter.outbound.GuardRegionsPlaceholders;
import com.uxplima.uxmessentials.holograms.adapter.HologramsWiring;
import com.uxplima.uxmessentials.holograms.application.port.LeaderboardEntry;
import com.uxplima.uxmessentials.holograms.application.port.LeaderboardProviders;
import com.uxplima.uxmessentials.homes.adapter.HomesWiring;
import com.uxplima.uxmessentials.homes.adapter.outbound.RepositoryHomeRespawnLocator;
import com.uxplima.uxmessentials.homes.adapter.outbound.api.HomeQueries;
import com.uxplima.uxmessentials.homes.application.HomeRespawnLocator;
import com.uxplima.uxmessentials.homes.application.port.HomeEconomy;
import com.uxplima.uxmessentials.invrollback.adapter.InvrollbackWiring;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.api.InvRollbackActions;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.api.InvRollbackQueries;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldWiring;
import com.uxplima.uxmessentials.kits.adapter.KitsWiring;
import com.uxplima.uxmessentials.kits.adapter.outbound.api.KitQueries;
import com.uxplima.uxmessentials.kits.application.port.KitEconomy;
import com.uxplima.uxmessentials.messaging.adapter.MessagingWiring;
import com.uxplima.uxmessentials.messaging.adapter.MutableAfkStatus;
import com.uxplima.uxmessentials.messaging.adapter.MutableMutePolicy;
import com.uxplima.uxmessentials.messaging.adapter.outbound.AuthorityVanishVisibility;
import com.uxplima.uxmessentials.messaging.adapter.outbound.PresenceAfkStatus;
import com.uxplima.uxmessentials.messaging.adapter.outbound.api.MessagingQueries;
import com.uxplima.uxmessentials.migration.MigrationModule;
import com.uxplima.uxmessentials.migration.adapter.DataDirBackupSnapshot;
import com.uxplima.uxmessentials.migration.adapter.ImportTargets;
import com.uxplima.uxmessentials.migration.adapter.MigrationImportService;
import com.uxplima.uxmessentials.migration.adapter.MigrationWiring;
import com.uxplima.uxmessentials.moderation.adapter.ModerationWiring;
import com.uxplima.uxmessentials.moderation.adapter.outbound.api.ModerationQueries;
import com.uxplima.uxmessentials.nametags.adapter.NametagsWiring;
import com.uxplima.uxmessentials.nametags.adapter.outbound.PresenterNametagsPlaceholders;
import com.uxplima.uxmessentials.npc.adapter.NpcWiring;
import com.uxplima.uxmessentials.persistence.communication.AnnouncementStores;
import com.uxplima.uxmessentials.persistence.ip.IpHistoryStores;
import com.uxplima.uxmessentials.persistence.ip.LegacyIpHistoryBackfill;
import com.uxplima.uxmessentials.persistence.ledger.ClaimLedgers;
import com.uxplima.uxmessentials.persistence.lookup.PlayerNameRepositories;
import com.uxplima.uxmessentials.persistence.menu.PlayerDataRepositories;
import com.uxplima.uxmessentials.persistence.notice.PlayerNoticeStores;
import com.uxplima.uxmessentials.persistence.playerstate.PlaytimeRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.security.SecurityKeyFile;
import com.uxplima.uxmessentials.playerstate.adapter.PlayerstateWiring;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.MirrorWindow;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.OthersGate;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.api.PlayerStateQueries;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.api.PlaytimeQueries;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.playerwarps.adapter.PlayerwarpsWiring;
import com.uxplima.uxmessentials.playerwarps.adapter.outbound.api.PlayerWarpQueries;
import com.uxplima.uxmessentials.poses.adapter.PosesWiring;
import com.uxplima.uxmessentials.presence.adapter.PresenceWiring;
import com.uxplima.uxmessentials.presence.adapter.outbound.api.PresenceQueries;
import com.uxplima.uxmessentials.ranks.adapter.RanksWiring;
import com.uxplima.uxmessentials.ranks.adapter.outbound.api.RanksActions;
import com.uxplima.uxmessentials.ranks.adapter.outbound.api.RanksQueries;
import com.uxplima.uxmessentials.ranks.application.port.OwedCredits;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.scoreboard.adapter.ScoreboardWiring;
import com.uxplima.uxmessentials.security.adapter.OperatorLock;
import com.uxplima.uxmessentials.security.adapter.SecurityWiring;
import com.uxplima.uxmessentials.security.adapter.inbound.listener.OperatorLockListener;
import com.uxplima.uxmessentials.security.adapter.outbound.ModerationLockoutBan;
import com.uxplima.uxmessentials.security.adapter.outbound.SessionSecurityPlaceholders;
import com.uxplima.uxmessentials.security.adapter.outbound.api.SecurityActions;
import com.uxplima.uxmessentials.security.adapter.outbound.api.SecurityQueries;
import com.uxplima.uxmessentials.security.application.SecurityConfig;
import com.uxplima.uxmessentials.security.application.port.LockoutBan;
import com.uxplima.uxmessentials.servertweaks.adapter.ServerTweaksWiring;
import com.uxplima.uxmessentials.servertweaks.adapter.outbound.ConfigServerTweaksPlaceholders;
import com.uxplima.uxmessentials.servertweaks.application.ServerTweaksConfig;
import com.uxplima.uxmessentials.shared.adapter.inbound.api.EngineMenuApi;
import com.uxplima.uxmessentials.shared.adapter.inbound.api.UxmEssentialsApiImpl;
import com.uxplima.uxmessentials.shared.adapter.inbound.cacherefresh.SharedCacheRefreshListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CatalogBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSpecCheck;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.GateBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.GuiRootBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.LocaleBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.LocalizedCommandVisibilityListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.UsageBinding;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementHubView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PickPlayerTile;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.api.MenuApi;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.api.MenuApiImpl;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.CommandActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.DataActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.EconomyActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.InfoPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.InputActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.IntegrationConditions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.ItemActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.ListConditions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.ListControlActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.LiveDataSources;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.LuckPermsGroupSource;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.MenuControlActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.MenuVocabulary;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.MessagingActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.MovementActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.NumericSpatialConditions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.PapiPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.PlayerDataPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.RequirementConditions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.SoundActions;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab.StringConditions;
import com.uxplima.uxmessentials.shared.adapter.inbound.ip.IpHistoryRecorder;
import com.uxplima.uxmessentials.shared.adapter.inbound.ip.RelaySetup;
import com.uxplima.uxmessentials.shared.adapter.inbound.lookup.NameCaseEvidenceListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.lookup.OnlinePlayerIndexListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.lookup.PlayerNameRecordingListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.networkpresence.NetworkPresenceListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.notice.KeptNoticeJoinListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.playerdata.PlayerDataLifecycleListener;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.FormReportingScreen;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.IpHashing;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ActionContexts;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.BukkitEventBridge;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridgeRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridges;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.PlayerQueries;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.QueryContexts;
import com.uxplima.uxmessentials.shared.adapter.outbound.bedrock.ProxyBedrock;
import com.uxplima.uxmessentials.shared.adapter.outbound.bedrock.ProxyBedrockWiring;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusWiring;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkPresenceWiring;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NoticeSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.SharedCacheRefresh;
import com.uxplima.uxmessentials.shared.adapter.outbound.chat.UxmChatStepBack;
import com.uxplima.uxmessentials.shared.adapter.outbound.claim.LibraryClaims;
import com.uxplima.uxmessentials.shared.adapter.outbound.config.CommandCatalogConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.Currencies;
import com.uxplima.uxmessentials.shared.adapter.outbound.currency.EconomyBackends;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.HeadDatabaseHook;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.PermissionQuery;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.VaultEconomyHook;
import com.uxplima.uxmessentials.shared.adapter.outbound.hooks.VaultPermissionHook;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.SystemLoggerBridge;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.CachingPlayerNameIndex;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.ServerKnownPlayers;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.LocaleResolver;
import com.uxplima.uxmessentials.shared.adapter.outbound.meta.PlayerMeta;
import com.uxplima.uxmessentials.shared.adapter.outbound.notice.KeptNoticeSettings;
import com.uxplima.uxmessentials.shared.adapter.outbound.notice.KeptNoticeSweep;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.BukkitPlayerFacts;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.BukkitServerMetrics;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.GateModerationPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.KitAccessPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.MenusMenuPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderContexts;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.ProviderEconomyPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RegistryModulesPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryHologramsPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryHomesPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryPlayerwarpsPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositorySkinPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryVaultsPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryVotePlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryWarpsPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.ServicesTeleportPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StaffStaffPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StoreCommunicationPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StorePlayerstatePlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StorePosesPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StorePresencePlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StoreRanksPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.StoreScoreboardPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.VillagersPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.playerdata.CachingPlayerDataStore;
import com.uxplima.uxmessentials.shared.adapter.outbound.protocol.ViaVersionClientProtocol;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HeadTextures;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.EngineTheme;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyleTags;
import com.uxplima.uxmessentials.shared.adapter.outbound.team.PlayerTeamCoordinator;
import com.uxplima.uxmessentials.shared.adapter.outbound.update.UpdateCheckSettings;
import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.RelayFilteredIpHistory;
import com.uxplima.uxmessentials.shared.application.command.CommandCatalog;
import com.uxplima.uxmessentials.shared.application.command.CommandCatalogRenderer;
import com.uxplima.uxmessentials.shared.application.command.CommandDefinition;
import com.uxplima.uxmessentials.shared.application.command.CommandId;
import com.uxplima.uxmessentials.shared.application.command.EffectiveCommand;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.message.DeferredPlayerNotices;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.FeatureModule;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.LoadCondition;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import com.uxplima.uxmessentials.shared.application.module.ModuleRegistry;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.application.port.ClientProtocol;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PendingPlayerNotices;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import com.uxplima.uxmessentials.shared.application.reload.ReloadTask;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.skin.adapter.SkinWiring;
import com.uxplima.uxmessentials.skin.adapter.outbound.api.SkinQueries;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.staff.adapter.StaffWiring;
import com.uxplima.uxmessentials.survival.adapter.SurvivalWiring;
import com.uxplima.uxmessentials.survival.application.port.SurvivalSales;
import com.uxplima.uxmessentials.tablist.adapter.TablistWiring;
import com.uxplima.uxmessentials.tablist.adapter.outbound.RendererTablistPlaceholders;
import com.uxplima.uxmessentials.teleport.adapter.MutableHomeRespawnLocator;
import com.uxplima.uxmessentials.teleport.adapter.MutableJailGate;
import com.uxplima.uxmessentials.teleport.adapter.MutableWarpRespawnLocator;
import com.uxplima.uxmessentials.teleport.adapter.TeleportWiring;
import com.uxplima.uxmessentials.teleport.adapter.outbound.LinkedTeleportFee;
import com.uxplima.uxmessentials.teleport.adapter.outbound.api.TeleportQueries;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.trade.adapter.TradeWiring;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeSessions;
import com.uxplima.uxmessentials.trade.adapter.outbound.SessionsTradePlaceholders;
import com.uxplima.uxmessentials.trade.adapter.outbound.api.TradeQueries;
import com.uxplima.uxmessentials.trade.application.port.TradeEconomy;
import com.uxplima.uxmessentials.vanish.adapter.VanishWiring;
import com.uxplima.uxmessentials.vanish.adapter.outbound.api.VanishQueries;
import com.uxplima.uxmessentials.vaults.adapter.VaultsWiring;
import com.uxplima.uxmessentials.vaults.adapter.outbound.api.VaultQueries;
import com.uxplima.uxmessentials.villagers.adapter.VillagersWiring;
import com.uxplima.uxmessentials.vote.adapter.VoteWiring;
import com.uxplima.uxmessentials.vote.adapter.outbound.api.VoteQueries;
import com.uxplima.uxmessentials.warps.adapter.WarpsWiring;
import com.uxplima.uxmessentials.warps.adapter.outbound.RepositoryWarpRespawnLocator;
import com.uxplima.uxmessentials.warps.adapter.outbound.api.WarpQueries;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmessentials.worlds.adapter.WorldScope;
import com.uxplima.uxmessentials.worlds.adapter.WorldsWiring;
import com.uxplima.uxmessentials.worlds.adapter.outbound.LinkedWorldEntryFee;
import com.uxplima.uxmessentials.worlds.adapter.outbound.TeleportRescueTargets;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldFolders;
import com.uxplima.uxmessentials.worlds.adapter.outbound.api.WorldQueries;
import com.uxplima.uxmessentials.worlds.application.port.RescueTargets;
import com.uxplima.uxmessentials.worlds.application.port.WorldEntryFee;
import com.uxplima.uxmlib.advancement.Toasts;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.gui.Guis;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.Integrations;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.HeadQuery;
import com.uxplima.uxmlib.menu.providers.IconProviderRegistry;
import com.uxplima.uxmlib.menu.providers.IconProviders;
import com.uxplima.uxmlib.menu.render.EditorRenderer;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.LastMenu;
import com.uxplima.uxmlib.menu.runtime.LastMenuCleanupListener;
import com.uxplima.uxmlib.menu.runtime.MenuAntiDupeListener;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.menu.runtime.MenuTextPrompt;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * The single hand-rolled DI site. Consults the {@link ModuleRegistry} so a disabled module wires
 * nothing: no adapters, no commands, no listeners, no migrations, no runtime state.
 *
 * <p>The wiring invariant: the only path to constructing a context's adapters is through its enabled
 * {@code FeatureModule}. Nothing here news up a context's classes directly; the loop starts each
 * enabled module and the module owns its own construction inside {@code start}. The {@code JavaPlugin}
 * is held only here, in bootstrap: it never leaks into application or adapter code.
 */
@NullMarked
public final class PluginModule {

    /**
     * How many known player names the name index holds in memory when the config says nothing. Roughly 120 bytes
     * an entry, and a name outside the window still resolves when its case matches exactly.
     */
    private static final int DEFAULT_NAME_INDEX_SIZE = 50_000;

    /** How often a connected player's mute is read again from the database. */
    private static final java.time.Duration MUTE_REFRESH = java.time.Duration.ofSeconds(60);

    private PluginModule() {}

    /** The theme the engine draws in, recorded during wiring; a module wired before it is a composition-root defect. */
    private static EngineTheme engineTheme(CloseableResources resources) {
        return Objects.requireNonNull(resources.engineTheme(), "engineTheme");
    }

    /**
     * Keeps the pre-0.6.0 {@code MenuApi} service registered, so a plugin that already loads it keeps working while
     * the published {@code UxmEssentialsApi.menus()} surface takes over. Both write into the same bindings, so a
     * duplicate id still throws across the two.
     */
    // The whole point of this method is to use the deprecated surface one last time, in one place.
    @SuppressWarnings("removal")
    private static void registerLegacyMenuApi(
            JavaPlugin plugin, MenuBindings bindings, ItemRenderer renderer, IconProviderRegistry icons) {
        MenuApi legacy = new MenuApiImpl(bindings, renderer, icons);
        plugin.getServer().getServicesManager().register(MenuApi.class, legacy, plugin, ServicePriority.Normal);
    }

    /** Wires the plugin and returns the resources to close on disable. */
    public static CloseableResources wire(JavaPlugin plugin) {
        Logger log = plugin.getLogger();
        CloseableResources resources = new CloseableResources(log);
        // Assigned before any module is wired: the plugin loads at STARTUP so that the default world can reach
        // getDefaultWorldGenerator, which means every wiring step below runs with no worlds loaded. Anything that
        // needs one hands its work to the world phase (see WorldPhase).
        resources.worldPhase(new WorldPhase(plugin.getServer(), log));
        return closeOnFailure(resources, () -> wireUnchecked(plugin, resources));
    }

    /**
     * Owns the partially built runtime from the first acquired resource onward. A bootstrap failure therefore
     * tears down the same reverse-order hook chain as a normal disable instead of leaking a pool, scheduler,
     * channel or half-started module until the server process exits.
     */
    static CloseableResources closeOnFailure(CloseableResources resources, Supplier<CloseableResources> wiring) {
        try {
            return wiring.get();
        } catch (RuntimeException | Error failure) {
            resources.close();
            throw failure;
        }
    }

    private static CloseableResources wireUnchecked(JavaPlugin plugin, CloseableResources resources) {
        Logger log = plugin.getLogger();
        com.uxplima.uxmessentials.shared.application.port.Logger kernelLog = KernelWiring.logger(plugin);
        ConfigStore config = KernelWiring.loadConfig(plugin, kernelLog);
        // The colours, from the file the server shares with the other plugins it runs of ours. Read before the
        // catalog, because the catalog styles every line with them when it reads a language.
        Path themeFolder = plugin.getDataFolder().toPath();
        EngineTheme engineTheme = new EngineTheme(themeFolder);
        ModuleRegistry registry = new DefaultModuleRegistry();
        // Opened before the kernel, because on a network the kernel's cooldowns live in the database. The pool is
        // closed last (pushed first), after every module has stopped and drained its writes.
        Persistence persistence = KernelWiring.openPersistence(plugin, config, kernelLog, registry);
        resources.onClose(persistence::close);
        // One-time kit claims, cooldowns and the daily reward stamp are shared through the database on a network, so
        // a player switching backends is not granted them again by each one. A single server keeps them in PDC.
        boolean networked = NetworkConfig.from(config).enabled();
        KernelWiring.Kernel wiredKernel = KernelWiring.wire(
                plugin,
                config,
                kernelLog,
                engineTheme,
                networked ? Optional.of(ClaimLedgers.claims(persistence)) : Optional.empty());
        KernelPorts kernel = wiredKernel.ports();
        // The hand-wired hub registry every module's management GUI plugs into. Built once here and handed to
        // the hub command below; module wiring (SP1+) registers each module's opener into it. Empty until then.
        ManagementGuiRegistry guiRegistry = new ManagementGuiRegistry();
        // The two things every /uxmess reload re-reads, registered before any module wiring so they always run
        // first: the config tree (swapped atomically behind the ConfigStore) and the message catalogs. A module
        // step registered later therefore reads the fresh tree, never the one it was wired from. Both are pure
        // file re-reads, which is what lets the whole run go off-tick.
        resources.addReloadTask(ReloadTask.kernel("config", config::reload, "re-read from disk"));
        // The theme is its own step rather than part of the config step: it is its own file, and an operator who
        // changes one colour should see the reason for a failure named as the theme rather than as the config. It
        // runs before the messages step, which styles every line with the colours this one has just read.
        resources.engineTheme(engineTheme);
        resources.addReloadTask(ReloadTask.kernel(
                "theme",
                () -> {
                    engineTheme.reload();
                    // One theme for every reader: the lines, where a window title sits, the glyph a tile opens with,
                    // and the menu engine.
                    StyleTags.use(engineTheme.get());
                },
                "colours re-read from disk"));
        resources.addReloadTask(
                ReloadTask.kernel("messages", wiredKernel.catalog()::reload, "catalogs re-read from disk"));
        // Every published command is wrapped so the requesting player's locale binds at the boundary.
        resources.gateBinding(new GateBinding(kernel.messages()));
        resources.localeBinding(new LocaleBinding(wiredKernel.resolver(), kernel.messages(), kernel.log()));
        // A bare arg-only command answers with its usage instead of Brigadier's red parse error; injected
        // between the catalog and the locale wrap so the usage line resolves in the player's language.
        resources.usageBinding(new UsageBinding(kernel.messages()));

        // Reads each player's shared claims during the asynchronous pre-login, carries this server's PDC copy over
        // on their first networked join, and lets them go on quit.
        wiredKernel.networkClaims().ifPresent(claims -> {
            com.uxplima.uxmessentials.shared.adapter.inbound.ledger.NetworkClaimsListener listener =
                    new com.uxplima.uxmessentials.shared.adapter.inbound.ledger.NetworkClaimsListener(
                            claims,
                            new com.uxplima.uxmessentials.shared.adapter.outbound.ledger.PdcLocalClaims(plugin),
                            kernel.scheduler(),
                            kernel.log());
            resources.addListener(listener);
            listener.adoptOnline(plugin.getServer().getOnlinePlayers());
            // Closed before the pool (resources close last-in first-out), so a reset or a stamp queued while the
            // server stops still reaches the database.
            resources.onClose(() -> claims.drain(java.time.Duration.ofSeconds(10)));
        });

        // The name index is where a typed name becomes an account, for every context. The warm reads the database,
        // so it goes to the async seam; the command path only ever touches the in-memory map the warm fills.
        CachingPlayerNameIndex nameIndex = wiredKernel.nameIndex();
        PlayerNameRepository nameStore = PlayerNameRepositories.jooq(persistence);
        int nameIndexSize = config.getInt("lookup.name-index-size", DEFAULT_NAME_INDEX_SIZE);
        ServerKnownPlayers serverPlayers = new ServerKnownPlayers(
                plugin.getServer(),
                kernel.scheduler(),
                new com.uxplima.uxmessentials.persistence.lookup.JooqPlayerNameRepository(persistence.dsl()),
                kernelLog);
        kernel.scheduler().async(() -> {
            nameIndex.backWith(nameStore, nameIndexSize);
            // Every backend adds the players only its own data knows, whatever the others already wrote; it adds
            // only what the list lacks, so it runs at every start.
            if (serverPlayers.recordAll() > 0) {
                nameIndex.rereadSharedNames();
            }
        });
        resources.addListener(new PlayerNameRecordingListener(nameIndex));
        // Who is connected, for the lookup port's online answers. The players already online are seeded here, on
        // the enable thread, so a plugin reload does not forget them.
        resources.addListener(new OnlinePlayerIndexListener(wiredKernel.online()));
        // Only a completed join is evidence of an offline-mode network, never the players a reload finds online: a
        // fake player another plugin keeps in the list carries a version 3 uuid on any server.
        resources.addListener(new NameCaseEvidenceListener(wiredKernel.nameCase()));
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            wiredKernel
                    .online()
                    .joined(com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(online), online);
        }

        // The cross-server bus is a kernel concern (one per backend), built before the modules so each context
        // that opts into sync registers its listener and wraps its repository through the Bus handle. The
        // channel is registered only after every listener is in place (start, below); a disabled backend gets a
        // no-op bus and registers no channel, so the single-server path is unchanged.
        BusWiring.Wired bus = BusWiring.wire(plugin, config, kernel.scheduler(), kernel.log());
        resources.onClose(bus::stop);
        // Which backend each online player is on, built over the bus before the modules so a context that names a
        // player can ask it. The players already online are seeded here, on the enable thread, so a plugin reload
        // does not forget them; their join frames are dropped by the stopped transport, and the first roster
        // announcement after the bus starts carries them instead.
        NetworkPresenceWiring.Wired networkPresence = NetworkPresenceWiring.wire(
                bus.bus(),
                NetworkConfig.from(config),
                nameIndex,
                wiredKernel.nameCase(),
                kernel.scheduler(),
                kernel.log());
        resources.onClose(networkPresence::stop);
        // A typed player argument is matched through the lookup's name rules and, for a player not here, the roster.
        PlayerArgument.bind(kernel.playerLookup(), networkPresence.presence());
        resources.onClose(PlayerArgument::unbind);
        resources.addListener(new NetworkPresenceListener(networkPresence.track()));
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            networkPresence
                    .track()
                    .joined(new com.uxplima.uxmessentials.shared.domain.PlayerRef(
                            online.getUniqueId(), online.getName()));
        }

        // The optional-plugin hook façade: resolved once here (plugin presence is stable for the run) over the
        // registered hooks, each binding to its real impl when its soft-depend is installed or to a no-op default
        // otherwise. The Vault economy/permission, NBT-API and HeadDatabase hooks join the worked PlaceholderAPI
        // example here; later integration features (the item providers) add their hook the same way and read
        // their capability from resources.hooks(). A missing soft-depend never loads an
        // external class: the no-op default carries none, so there is no NoClassDefFoundError path. Resolved
        // before the menu engine so the renderer's skull provider can read the HeadDatabase capability for hdb:<id>.
        // This plugin loads at STARTUP, before Vault enables, so each integration answers with its no-op until
        // the server has loaded and is bound then, behind the same capability every caller already holds.
        Integrations hooks = Integrations.resolveWhenLoaded(
                plugin,
                new SystemLoggerBridge(plugin.getName(), kernel.log()),
                List.of(new VaultEconomyHook(), new VaultPermissionHook(), new HeadDatabaseHook(kernel.log())));
        resources.hooks(hooks);

        GuiText guiText = new GuiText(kernel.messages());
        // The data-driven menu engine: one binding façade holds every feature's handlers, and the renderer and
        // click listener share those exact registry instances so a feature registering behaviour after wiring is
        // seen by the already-built engine. The single click listener is installed once here, before any feature
        // wires, and both it and the open windows are torn down on disable so a reload re-installs cleanly. The
        // façade and the bindings are threaded into module wiring (the warp sound selector is the first feature to
        // register its bindings and open a spec through them); every other feature menu goes the same path.
        MenuBindings menuBindings = new MenuBindings();
        // The icon chain backs every menu item's material field: the skull and equipment providers, the four
        // custom-item providers (ItemsAdder/Oraxen/Nexo/CraftEngine/MMOItems, reached reflectively behind a guard),
        // and the HeadDatabase provider over the just-resolved hook. So skull:/itemsadder:/hdb: etc. resolve when
        // the backing plugin is installed and degrade to the plain material when it is not. The plain two-arg
        // ItemRenderer used by feature menus uses only the no-dependency default chain (skull + equipment); this
        // composition-root renderer adds the plugin-backed sources. The runtime tail is the seam the dev-API adds
        // to: one shared IconProviderRegistry the renderer's chain consults after every built-in, so a plugin that
        // registers a custom material-spec prefix through MenuApi resolves on the very next render, and, being
        // last, can never shadow a built-in prefix.
        IconProviderRegistry runtimeIcons = new IconProviderRegistry();
        ItemRenderer menuItemRenderer = new ItemRenderer(
                guiText,
                engineTheme,
                menuBindings.placeholders(),
                IconProviders.full(plugin.getServer(), EngineLog.of(kernel.log()), hooks.capability(HeadQuery.class))
                        .withRuntime(runtimeIcons));
        MenuRenderer menuRenderer =
                new MenuRenderer(menuItemRenderer, menuBindings.conditions(), menuBindings.contents());
        // The public dev-API: another plugin loads MenuApi from the ServicesManager to register its own actions
        // (which cover custom buttons), requirements, placeholders, list sources and icon providers into these very
        // bindings, and to build a menu-styled item through this same renderer. Registered at Normal so a menu that
        // names a custom id resolves it after the owning plugin has enabled and re-validated (via /uxmess reload or
        // /menu reload). Paper clears the ServicesManager on disable, so no explicit teardown is needed here.
        registerLegacyMenuApi(plugin, menuBindings, menuItemRenderer, runtimeIcons);
        kernel.log().info("event=menu_api_registered");
        // The front door of the published developer API. Both halves are registered: the ServicesManager entry for a
        // consumer that enables after us, and the static holder for one that enables before us or wants its
        // registrations restored after a reload. The holder is withdrawn on disable so a consumer asking during
        // shutdown gets null rather than a façade over a torn-down engine.
        // The read surfaces the API hands out. Created here, before the front door is published, and filled later as
        // each enabled context wires: the front door has to be up early enough for a consumer that enables before us,
        // and the contexts only exist once the modules have wired.
        QueryContexts queries = QueryContexts.empty();
        // The write surfaces, filled the same way. Separate from the read ones because a consumer holding a query
        // surface must not be able to reach a write through it, which is the promise the documentation makes.
        ActionContexts actions = ActionContexts.empty();
        UxmEssentialsApi devApi = new UxmEssentialsApiImpl(
                plugin.getPluginMeta().getVersion(),
                registry,
                () -> config,
                new EngineMenuApi(menuBindings, menuItemRenderer, runtimeIcons),
                queries,
                actions,
                new CommandFeedback(kernel.messages()),
                new PlayerQueries(kernel.playerLookup(), kernel.scheduler()));
        plugin.getServer()
                .getServicesManager()
                .register(UxmEssentialsApi.class, devApi, plugin, ServicePriority.Normal);
        UxmApiHolder.install(devApi);
        resources.onClose(UxmApiHolder::uninstall);
        // The audit channel every module writes through, published as the feed the Discord bridge mirrors. Registered
        // before any module wires so a line written while the server starts is already on it.
        AuditChannel auditChannel = new AuditChannel(kernel.log());
        plugin.getServer().getServicesManager().register(AuditFeed.class, auditChannel, plugin, ServicePriority.Normal);
        resources.onClose(() -> plugin.getServer().getServicesManager().unregister(AuditFeed.class, auditChannel));
        // Every domain fact the plugin publishes becomes a Bukkit event for whoever is listening. One subscriber for
        // all twenty contexts, and it costs a map lookup when nobody is listening, which is the ordinary case.
        EventBridgeRegistry bridgeRegistry = new EventBridgeRegistry();
        EventBridges.installAll(bridgeRegistry, kernel.messages());
        BukkitEventBridge bridge = new BukkitEventBridge(
                bridgeRegistry, kernel.scheduler(), plugin.getServer().getPluginManager(), kernel.log());
        InProcessDomainEventPublisher publishedEvents = (InProcessDomainEventPublisher) kernel.events();
        publishedEvents.subscribe(bridge);
        resources.onClose(() -> publishedEvents.unsubscribe(bridge));
        kernel.log()
                .info(
                        "event=dev_api_registered version={} bridged_events={}",
                        devApi.version(),
                        String.valueOf(bridgeRegistry.bridged().size()));
        // The editor renderer is the typed-property capability the same engine grows: a property editor is a
        // MenuHolder window the one listener routes and the one shutdown tears down, so the renderer is threaded into
        // both the listener (it repaints an editor after a property click) and the façade (it opens one). The façade
        // is built first so the listener can borrow its selector and confirm openers. What a property's click hook
        // uses to open a picker or a remove-confirm as an engine child window, and thread them into the editor click
        // context.
        EditorRenderer menuEditorRenderer = new EditorRenderer(guiText, engineTheme);
        // The action and condition registries are handed to the façade too, so an open runs a spec's open-actions and
        // gates on its open-requirement. The same registries the click listener resolves against, so an open-action
        // and a click action reach the identical handler. A menu's open-command opening it (see MenuOpenCommand)
        // therefore fires that menu's open-actions on open, which is what "pre-open" command actions reduce to.
        // The reopen tracker /menu last reads: one instance owned by the engine, remembering the last subject-less
        // (custom) menu each player had open. The façade records into it on open; a quit listener clears the entry
        // so it never retains an offline player; and the custommenus wiring hands the same instance to the /menu
        // command so `last` reopens what open recorded.
        LastMenu lastMenu = new LastMenu();
        // The Bedrock hybrid seam: resolve once which Bedrock plugin is installed and pick the detector and the
        // form screen accordingly: the Floodgate/Cumulus-backed pair when present, a Geyser-only detector when
        // Geyser runs without Floodgate, otherwise the always-false NONE detector and the no-op NONE screen. Only
        // the enabled branch of each forServer names an org.geysermc class, so a Java-only server never loads
        // Floodgate, Geyser or Cumulus. Both are threaded into the façade so the open choke-point can redirect a
        // Bedrock viewer to a native SimpleForm; the detector is also held on resources.bedrock() for any other
        // consumer. A Java viewer (isBedrock false) opens the chest window untouched.
        // This plugin enables at STARTUP, before Floodgate whatever load order it declares, so a choice made here
        // was NONE for the life of the server. The resolving pair asks again on each use until a backend answers,
        // and the line operators read is written once the server has finished loading.
        // With neither Floodgate nor Geyser here, Geyser on the proxy still knows the Bedrock players: the proxy
        // plugin names them over the bus and shows them forms, so that relay answers where no local plugin does.
        Optional<ProxyBedrockWiring.Wired> proxyBedrock = ProxyBedrockWiring.wire(
                plugin, NetworkConfig.from(config), bus.bus(), kernel.scheduler(), kernel.log());
        proxyBedrock.ifPresent(relay -> {
            resources.addListener(relay.presence());
            resources.proxyBedrock(relay.relay());
        });
        BedrockDetector bedrock = BedrockDetector.resolving(
                plugin.getServer(),
                proxyBedrock.map(relay -> relay.relay().detector()).orElse(BedrockDetector.NONE));
        resources.bedrock(bedrock);
        BedrockScreen bedrockScreen = BedrockScreen.resolving(
                plugin.getServer(),
                proxyBedrock.map(relay -> relay.relay().screen()).orElse(BedrockScreen.NONE));
        resources.bedrockScreen(bedrockScreen);
        // The engine's menu forms are reported, so /menu open can tell its sender a Bedrock target was shown the menu.
        FormReportingScreen menuForms = new FormReportingScreen(bedrockScreen);
        resources.menuForms(menuForms);
        resources
                .worldPhase()
                .run("bedrock report", () -> kernel.log().info("event=bedrock_detector backend={}", bedrock.backend()));
        Menus menus = Menus.builder(menuRenderer, new PaperScheduler(plugin), menuBindings.lists())
                .editorRenderer(menuEditorRenderer)
                .openRegistries(menuBindings.actions(), menuBindings.conditions())
                .lastMenu(lastMenu)
                .bedrock(bedrock, menuForms)
                .pagedLists(menuBindings.pagedLists())
                .build();
        resources.addListener(new LastMenuCleanupListener(lastMenu));
        // Defence-in-depth over the engine's cancel-all-clicks invariant: strip a marked menu display item that ever
        // escapes into a player's real inventory (close-sweep + join-sweep). A separate listener from the menu router,
        // like the last-menu cleanup above.
        resources.addListener(new MenuAntiDupeListener(EngineLog.of(kernel.log())));
        // The server-wide click-cooldown floor (milliseconds), read from modules/custommenus/config.conf. Zero (the
        // default, opt-in) means no throttling, so menus open byte-identically until an operator sets a floor; a menu
        // may raise it further with its own click-cooldown key. The system clock is threaded in explicitly so the
        // anti-spam window is the same code path tests drive with a hand-advanced clock.
        long menuClickCooldownMs =
                config.scoped(ModuleId.of("custommenus").configRoot()).getLong("click-cooldown-ms", 0L);
        // The text-input seam an input: menu step drives is built later, inside wireModules (it needs the shared anvil
        // and the resolved Bedrock detector). The listener is built here, so its capability is threaded in through a
        // deferred reference the seam populates on enable, before any menu can be clicked, the same late-init pattern
        // the economy backends use. A confirm: step needs only the confirm opener, already available above.
        AtomicReference<TextInput> menuTextInputRef = new AtomicReference<>();
        // Through uxmLib's own prompt, so an input: step marked secret is never asked for in chat or on a sign.
        MenuTextPrompt menuTextPrompt = MenuTextPrompt.through(menuTextInputRef::get);
        // The click, page and refusal sounds every window plays are the operator's, in config.conf under menu.sounds.
        // The engine has none of its own, and a reload reads the file again.
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        resources.addReloadTask(ReloadTask.kernel("menu sounds", menuSounds::reload, "menu sounds re-read from disk"));
        MenuListener menuListener = MenuListener.builder(
                        menuRenderer,
                        menuBindings.actions(),
                        menuBindings.conditions(),
                        new PaperScheduler(plugin),
                        plugin)
                .editorRenderer(menuEditorRenderer)
                .selectorOpener(menus.selectorOpener())
                .confirmOpener(menus.confirmOpener())
                .clickCooldown(menuClickCooldownMs, System::currentTimeMillis)
                .pagedLists(menuBindings.pagedLists())
                .textPrompt(menuTextPrompt)
                .contents(menuBindings.contents())
                .feedback(menuSounds)
                .build();
        menuListener.install();
        // The console action in an operator menu is privileged, so it stays off unless the operator opts in via
        // modules/custommenus/config.conf (allow-console). Our own code-registered feature menus are unrestricted
        // this flag only governs the generic console action a disk-loaded menu can reference.
        boolean allowMenuConsole =
                config.scoped(ModuleId.of("custommenus").configRoot()).getBoolean("allow-console", false);
        // command-as-op used to ride on allow-console, so a file without its own allow-op keeps that answer.
        boolean allowMenuOp =
                config.scoped(ModuleId.of("custommenus").configRoot()).getBoolean("allow-op", allowMenuConsole);
        // The proxy connect seam shares the one BungeeCord/Velocity channel (npc and holograms build their own over
        // the same plugin-scoped channel; Paper drops them all on disable). Built once here as a local so the movement
        // slice's connect action is handed it directly, and also exposed on resources.serverConnector() for any other
        // consumer; with no proxy in front the frame is harmlessly discarded, which is the degraded single-server
        // behaviour. It is constructed before the vocab block so the same instance registers into both.
        ServerConnector menuServerConnector = new BukkitServerConnector(plugin, kernel.log());
        resources.serverConnector(menuServerConnector);
        MenuVocabulary.registerActions(menuBindings, menus, allowMenuConsole, kernel.log());
        // The input slice registers input/confirm so a spec that names input:<key>/confirm:<key> passes validation;
        // their real continuation-split behaviour lives in the click dispatcher, keyed off the ref's Continuation.
        InputActions.register(menuBindings, kernel.log());
        MenuVocabulary.registerConditions(menuBindings, kernel.permissions(), kernel.log());
        // The string slice of the condition vocabulary (contains, equals-ignorecase, regex, length, is-integer,
        // is-double, is-object) registers alongside the generic conditions; like the action slices it has its own
        // entry point so the MenuVocabulary.registerConditions signature stays untouched. It reads the placeholder
        // registry off the shared bindings internally to expand its operands, needs nothing else, and every
        // condition fails closed.
        StringConditions.register(menuBindings, kernel.log());
        // list-empty:<source> lets a window show its empty tile when a list source has nothing for the viewer.
        ListConditions.register(menuBindings, kernel.log());
        // The numeric/spatial slice of the condition vocabulary (compare, is-near, cuboid, world) registers alongside
        // the generic conditions with its own entry point, so the MenuVocabulary.registerConditions signature stays
        // untouched. compare is the config-reachable twin of papi-compare (whose named left/op/right args the loader
        // cannot fill from a token); the spatial gates read only the viewer's own location and world, and every
        // condition fails closed. The general numeric comparators/arithmetic are already reachable through expr.
        NumericSpatialConditions.register(menuBindings, kernel.log());
        MenuVocabulary.registerPlaceholders(menuBindings);
        // The built-in time/inventory/statistic placeholder pack (%server_date%, %world_time%, %empty_slots%,
        // %held_item%, %stat_<NAME>%, ...) every custom menu can read the viewer's live state with. Each read is the
        // viewer's own entity/world state resolved on the render thread that already owns it, so no scheduler hop is
        // needed; the stat_ prefix fallback sits beside the disjoint papi_/data_ families on the shared registry.
        InfoPlaceholders.register(menuBindings);
        // The two ready-made live roster sources (online-players, worlds) every custom menu can page with no code.
        // They reuse the engine's own Scheduler so a source can hop onto the global region thread to snapshot live
        // server state before serving it back to the off-tick list resolver. The entity/world API is off-limits on
        // the async thread a source runs on, so the global snapshot is the Folia-safe seam.
        LiveDataSources.register(menuBindings, kernel.scheduler());
        // The ready-made luckperms-groups source: every LuckPerms group as a menu entry (a rank list / rank-picker
        // with no feature code). LuckPerms is a soft-depend reached purely by reflection past a plugin-present guard
        // (an absent one loads no SDK class), and it is async-safe by design, so the source reads directly on the
        // async list thread with no region hop. Hence no Scheduler is threaded here, only the server (present-guard
        // + ServicesManager lookup) and the operator logger the fail-closed degrade warns through.
        LuckPermsGroupSource.register(menuBindings, plugin.getServer(), kernel.log());
        // The messaging slice of the vocabulary (message-to/whisper, broadcast(+json/legacy), action-bar, title,
        // toast, log) registers alongside the generic actions; its own registration entry point keeps the
        // MenuVocabulary signature untouched. The toast action pops through uxmLib's advancement-toast service,
        // which routes its cleanup through the library's Folia-aware scheduler.
        Toasts menuToasts = new Toasts(plugin, new PaperScheduler(plugin));
        MessagingActions.register(menuBindings, menuToasts, kernel.playerLookup(), kernel.log());
        // The player/command slice (chat-as-player, command-as-op, commandevent, command/console-random) registers
        // alongside the generic actions; like the messaging slice it has its own entry point so the MenuVocabulary
        // signature stays untouched. It reuses the same stateless click-command runner npc/holograms build, so the
        // temporary-op elevation is not reimplemented here; console-random honours the same allow-console gate as
        // the generic console action, and command-as-op its own allow-op.
        CommandActions.register(
                menuBindings, new BukkitClickCommandRunner(), allowMenuConsole, allowMenuOp, kernel.log());
        // The movement slice (teleport within this server, connect to another proxy backend) registers alongside the
        // generic actions; like the other slices it has its own entry point so the MenuVocabulary signature stays
        // untouched. It teleports through Paper's Folia-safe teleportAsync and reaches the proxy through the shared
        // connector built just above.
        MovementActions.register(menuBindings, menuServerConnector, kernel.log());
        // The menu-control slice (refresh, refresh-slot, reset-pagination/reset-page) registers alongside the other
        // slices; like them it has its own entry point so the MenuVocabulary signature stays untouched. Its actions
        // drive the very window they fire in through the MenuControl the click supplies, so they need only the shared
        // bindings and the operator logger: no live handle is threaded here.
        MenuControlActions.register(menuBindings, kernel.log());
        // The paged-list-control slice (list-sort, list-filter, list-search) registers alongside the other slices;
        // like them it has its own entry point so the MenuVocabulary signature stays untouched. Its actions drive the
        // very paged list they name through the MenuControl the click supplies, the same page-flip re-query path, so
        // they need only the shared bindings and the operator logger; the search prompt reuses the shared text-input
        // seam the input: step already drives.
        ListControlActions.register(menuBindings, kernel.log());
        // The sound slice (broadcast-sound/soundall to every online player, rawsound/raw-sound for a verbatim
        // namespaced resource-pack key) registers alongside the other slices; like them it has its own entry point
        // so the MenuVocabulary signature stays untouched. It shares the <key> [volume] [pitch] grammar the
        // in-place `sound` action reads, and needs only the shared bindings and the operator logger.
        SoundActions.register(menuBindings, kernel.log());
        PapiPlaceholders.registerInto(menuBindings);
        resources.onClose(() -> {
            menuListener.uninstall();
            menus.shutdown();
        });

        // The multi-currency seam over the economy's own backend set: a menu economy action and a warp fee spend
        // through the same backend. The configured default currency (custommenus config, vault out of the box)
        // is what an action with no explicit currency spec falls back to; the menu vocabulary reads this façade from
        // resources.currencies(). The economy module wires much later (wireEconomy, below), so the façade takes a
        // deferred reference to the registries and reads it on the first click: filled the moment economy is up.
        AtomicReference<EconomyBackends> menuCurrencyBackends = new AtomicReference<>();
        String defaultCurrency =
                config.scoped(ModuleId.of("custommenus").configRoot()).getString("default-currency", "vault");
        Currencies menuCurrencies = new Currencies(menuCurrencyBackends::get, kernel.log(), defaultCurrency);
        resources.currencies(menuCurrencies);
        // The economy slice of the vocabulary (give/take/set-money, give/take exp|levels|permission, points) is the
        // first consumer of that façade; it also grants/revokes permission nodes through the Vault permission seam,
        // a graceful no-op when Vault is absent. Registered here, after the currencies exist, into the same live
        // MenuBindings the earlier slices wrote to: its actions() registry is shared, so a click sees it at once.
        EconomyActions.register(menuBindings, menuCurrencies, hooks.capability(PermissionQuery.class), kernel.log());

        // The persistent player-data store reuses the plugin database (the same Flyway+jOOQ pattern every context
        // uses, V68's menu_player_data table) behind an in-memory cache, so the menu data actions and the
        // %..._value_<key>% placeholders read player-scoped data as entity-thread cache hits and persist their
        // writes off-tick. Cross-cutting menu substrate, so it is built here beside the currencies and hooks; its
        // join/quit cache lifecycle registers as a normal listener through the shared listener path.
        CachingPlayerDataStore playerData =
                new CachingPlayerDataStore(PlayerDataRepositories.jooq(persistence), kernel.scheduler());
        resources.playerData(playerData);
        resources.addListener(new PlayerDataLifecycleListener(playerData, kernel.scheduler()));
        // The item and player-data slices of the vocabulary (give/take/set-item; data-set/add/sub/mul/div/remove and
        // meta-set/add/remove) register alongside the earlier slices; like them they have their own entry points so
        // the MenuVocabulary signature stays untouched. The data actions write through the player-data store built
        // just above; the meta actions store PDC on the online viewer through a PlayerMeta over this plugin's one
        // namespace. Both register into the same live MenuBindings the earlier slices wrote to.
        PlayerMeta menuPlayerMeta = new PlayerMeta(plugin);
        ItemActions.register(menuBindings, kernel.log());
        DataActions.register(menuBindings, playerData, menuPlayerMeta, kernel.log());
        // The read side of the same two stores: %data_value_<k>%/%data_number_<k>% surface the durable player-data the
        // data-* actions write, and %meta_value_<k>% surfaces the PDC the meta-* actions write, so an operator can
        // display what a click stored. One placeholder fallback over the same store and PlayerMeta instances.
        PlayerDataPlaceholders.register(menuBindings, playerData, menuPlayerMeta);
        // The requirement slice of the condition vocabulary (has-money/exp/level/item/meta/empty-slots,
        // check-inventory) registers alongside the generic conditions; like the action slices it has its own entry
        // point so the MenuVocabulary.registerConditions signature stays untouched. It reads the same multi-currency
        // façade the economy actions do and the same PDC accessor the meta actions do, and every condition fails
        // closed. Registered into the live MenuBindings before the specs are validated, so a valued condition
        // resolves at startup.
        RequirementConditions.register(menuBindings, menuCurrencies, menuPlayerMeta, kernel.log());
        // The integration slice of the condition vocabulary (has-group/has-points/weather/cooldown, job,
        // worldguard-region) plus the paired set-cooldown action registers alongside the generic conditions; like the
        // other slices it has its own entry point so the MenuVocabulary.registerConditions signature stays untouched.
        // has-group rides the Vault permission seam (LuckPerms/etc. through Vault), has-points the same PlayerPoints
        // currency the economy actions reach, and cooldown/set-cooldown the shared PDC-backed Cooldowns port; job and
        // worldguard-region are soft-depends reached purely by reflection past a plugin-present guard (an absent one
        // loads no SDK class). Weather reads only the viewer's own world, and every condition fails closed.
        // ViaVersion, when installed, is the only thing that knows what version a translated client actually
        // speaks; without it every player reports UNKNOWN and the client-version condition passes for everyone.
        ClientProtocol clientProtocol = ViaVersionClientProtocol.bind(plugin.getServer(), kernel.log());
        IntegrationConditions.register(
                menuBindings,
                hooks.capability(PermissionQuery.class),
                menuCurrencies,
                kernel.cooldowns(),
                clientProtocol,
                plugin.getServer(),
                kernel.log());

        // The caches the running modules serve players from, filled as each one wires, so the importer built
        // below writes through those caches rather than past them.
        ImportTargets importTargets = new ImportTargets(kernel.log());
        PlaceholderContexts placeholders = wireModules(
                plugin,
                registry,
                config,
                kernel,
                auditChannel,
                queries,
                actions,
                importTargets,
                persistence,
                resources,
                log,
                bus.bus(),
                () -> bus.peers()
                        .map(peers -> peers.liveServerIds(System.currentTimeMillis()))
                        .orElse(java.util.Set.of()),
                bus.health(),
                hooks,
                guiRegistry,
                menus,
                menuBindings,
                menuCurrencyBackends,
                menuTextInputRef,
                wiredKernel.resolver()::resolve,
                networkPresence.presence(),
                networkPresence.track(),
                wiredKernel.networkClaims(),
                wiredKernel.nameIndex());
        bus.start();
        networkPresence.start();
        // Every module has registered its resync by now. The proxy cannot relay a frame to an empty backend, so the
        // caches peers change reload when this backend fills again and on a bounded timer; off the network, never.
        SharedCacheRefresh cacheRefresh = SharedCacheRefresh.wire(
                NetworkConfig.from(config),
                bus.bus().registry(),
                kernel.scheduler(),
                kernel.log(),
                plugin.getServer().getOnlinePlayers().size());
        resources.addListener(new SharedCacheRefreshListener(cacheRefresh));
        cacheRefresh.start();
        resources.onClose(cacheRefresh::stop);
        // PlaceholderAPI is installed but not yet enabled while this STARTUP plugin enables, so the expansion is
        // registered by the world phase, on ServerLoadEvent, and the doctor reads whether it published then.
        AtomicReference<PlaceholderApiSupport.@Nullable Registration> placeholderRegistration = new AtomicReference<>();
        resources
                .worldPhase()
                .run(
                        "placeholder expansion",
                        () -> placeholderRegistration.set(
                                registerPlaceholders(plugin, placeholders, resources, kernel.log())
                                        .orElse(null)));
        BooleanSupplier placeholdersPublished = () -> {
            PlaceholderApiSupport.Registration open = placeholderRegistration.get();
            return open != null && open.answersAny();
        };
        BooleanSupplier placeholdersCurrentForm = () -> {
            PlaceholderApiSupport.Registration open = placeholderRegistration.get();
            return open != null && open.answersCurrentForm();
        };
        BooleanSupplier placeholderGroupsEnabled = () -> !placeholders.isEmpty();
        // Cross-cutting server-integration polish (1.21+ pause-menu links + opt-in update checker + map-marker
        // integration). These belong to no feature context: the update checker
        // off by default, built on the uxmLib update toolkit. Self-registers its permission-gated join notice and
        // returns a stop hook for its recurring check, and the map-marker integration renders warps/spawns onto
        // Dynmap/squaremap when one is installed (homes opt-in).
        IntegrationsWiring.Wired integrations =
                IntegrationsWiring.wire(plugin, config, kernel, persistence, resources.worldPhase());
        resources.onClose(integrations.stop());
        resources.addReloadTask(ReloadTask.kernel(
                "map markers", integrations.redrawMarkers(), "warp and spawn markers drawn again on the web map"));
        // Registered after the messages step, so a reload sends each player the links in the words it has just read.
        IntegrationsWiring.PauseLinks pauseLinks = IntegrationsWiring.serverLinks(plugin, kernel);
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.serverlinks.ServerLinksListener(
                pauseLinks.applier()::sendTo, pauseLinks.applier()::forget));
        resources.onClose(pauseLinks.stop());
        resources.addReloadTask(ReloadTask.kernel(
                "server links", pauseLinks.reload(), "pause-menu links re-read and sent to every player"));
        MigrationImportNode importNode =
                wireMigration(plugin, registry, config, kernel, persistence, auditChannel, importTargets, bus.bus());
        List<HealthCheck> healthChecks = healthChecks(
                plugin,
                registry,
                config,
                persistence,
                bus,
                resources,
                placeholdersPublished,
                placeholdersCurrentForm,
                placeholderGroupsEnabled);
        // The management-GUI hub is bootstrap-level (no feature context owns it): /uxmess gui draws the
        // ManagementGuiRegistry entries the viewer is permitted, each opening that module's own GUI. The
        // registry is constructed here and is threaded to module wiring (SP1+ each registers its opener);
        // an empty registry is the valid first state, so /uxmess gui replies with the empty-hub line until a
        // module plugs in. Geometry/materials load disk-first then bundled from modules/management/gui/hub.conf.
        GuiLayouts guiLayouts = new GuiLayouts(plugin.getDataFolder().toPath(), kernel.log());
        EntityListLayout hubLayout =
                guiLayouts.loadEntityList("management", "hub", EntityListLayout.paginatedDefault(Material.NETHER_STAR));
        ManagementHubView hub = new ManagementHubView(menus, guiText, kernel.permissions(), guiRegistry, hubLayout);
        GuiSubcommand guiNode = new GuiSubcommand(guiRegistry, hub, kernel.permissions(), kernel.messages());
        UxmessCommand uxmessCommand = new UxmessCommand(
                registry,
                config,
                importNode,
                guiNode,
                new PermissionsSubcommand(plugin.getDataFolder().toPath(), kernel.log(), kernel.messages()),
                new PlaceholdersSubcommand(plugin.getDataFolder().toPath(), kernel.log(), kernel.messages()),
                kernel.scheduler(),
                healthChecks,
                resources.reloadTasks(),
                kernel.messages());
        resources.addCommand(uxmessCommand);
        resources.onClose(uxmessCommand::close);
        // /lang is cross-cutting (not a feature context), so it is wired here in the bootstrap surface.
        resources.addCommand(new LangCommand(
                wiredKernel.localeStore(),
                wiredKernel.catalog(),
                kernel.messages(),
                kernel.messageSink(),
                wiredKernel.resolver(),
                kernel.playerLookup(),
                kernel.scheduler()));
        // /backup reuses the migration importer's data-dir snapshot (a "backup-" prefixed copy of the
        // bundled .conf state), run off-tick through the Scheduler. Operator-level, so it too lives here.
        resources.addCommand(new BackupCommand(
                new DataDirBackupSnapshot(plugin.getDataFolder().toPath(), "backup", kernel.log()),
                kernel.scheduler(),
                kernel.log(),
                kernel.messages()));
        // /help is cross-cutting too. It reads the same resolved, module-filtered registration set the plugin
        // publishes (supplied lazily so it reflects every catalog rename and disable) and filters it per the
        // sender's own permission. The supplier is evaluated on each invocation, well after wiring completes.
        // /help lists only the commands this plugin registers, not the ones left to uxmChat.
        UxmChatStepBack chat = new UxmChatStepBack(plugin.getServer());
        resources.addCommand(new HelpCommand(
                () -> resources.commands().stream()
                        .filter(command -> !chat.coversCommand(command.commandId()))
                        .toList(),
                kernel.messages()));
        // Resolved last, once every module and the bootstrap commands have contributed, so the catalog sees
        // the full default surface before it applies the operator's rename/alias/disable choices.
        applyCatalog(plugin, kernel, wiredKernel.resolver(), resources);
        // The language each client reads, kept for the lines written off the command's thread.
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.locale.ClientLocaleListener(
                wiredKernel.resolver().clients()));
        // A language an operator set for a player who was away, handed over when they join.
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.locale.SharedLanguageListener(
                wiredKernel.localeStore()));
        resources.onClose(wiredKernel.localeStore()::flush);
        return resources;
    }

    private static void applyCatalog(
            JavaPlugin plugin, KernelPorts kernel, LocaleResolver resolver, CloseableResources resources) {
        // The command reference is generated from CommandSpecCatalog, so a registration it does not describe is a
        // reference that is wrong; say so where a developer starting a server will read it.
        CommandSpecCheck.problems(resources.registered())
                .forEach(problem -> kernel.log().warn("command catalogue: {}", problem));
        List<CommandDefinition> defs = CommandAliasDefaults.augment(resources.registered().stream()
                .map(r -> new CommandDefinition(new CommandId(r.commandId()), r.defaultName(), r.defaultAliases()))
                .toList());
        CommandCatalogConfig.Loaded loaded =
                new CommandCatalogConfig(plugin.getDataFolder().toPath(), kernel.log()).loadAll();
        // A word another plugin of ours ships belongs to that plugin while it is installed, rather than to
        // whichever of the two the server happened to load last. See FamilyCommandWords.
        CommandCatalog.Resolution resolution = CommandCatalog.resolve(
                defs,
                loaded.overrides(),
                loaded.guiDefault(),
                FamilyCommandWords.reservedOn(plugin.getServer().getPluginManager()));
        resolution.warnings().forEach(w -> kernel.log().warn("command catalog: {}", w.message()));
        // Seed the editable root file from the resolved surface so a fresh install lands a self-documenting
        // commands.conf. The loader above first migrates the historical commands/commands.conf location.
        writeDefaultCatalog(plugin, resolution.effective(), kernel.log());
        Map<String, EffectiveCommand> byId =
                resolution.effective().stream().collect(Collectors.toMap(e -> e.id().value(), e -> e));
        resources.catalogBinding(new CatalogBinding(byId));
        resources.addListener(new LocalizedCommandVisibilityListener(
                resolution.effective(),
                resolver,
                plugin.getPluginMeta().getName().toLowerCase(Locale.ROOT)));
        // The GUI binding reuses the same resolved map so a command's gui flag and rename agree on one entry.
        resources.guiRootBinding(new GuiRootBinding(byId));
    }

    private static void writeDefaultCatalog(
            JavaPlugin plugin,
            List<EffectiveCommand> effective,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve("commands.conf");
        // A split legacy catalog remains supported as a deprecated fallback. Do not silently flatten it because
        // preserving operator comments and unknown future command ids matters more than forcing the new layout.
        if (Files.exists(file) || Files.exists(dataFolder.resolve("commands"))) {
            return;
        }
        try {
            Files.createDirectories(dataFolder);
            Files.writeString(file, CommandCatalogRenderer.render(effective));
            log.info("wrote default command catalog with {} commands", effective.size());
        } catch (IOException failure) {
            log.error("failed to write default command catalog to " + file, failure);
        }
    }

    /** @return the published expansions, whose state the doctor's placeholders line reports. */
    private static Optional<PlaceholderApiSupport.Registration> registerPlaceholders(
            JavaPlugin plugin,
            PlaceholderContexts placeholders,
            CloseableResources resources,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        // The PlaceholderAPI expansion is registered only when the plugin is present and at least one context
        // contributed a read seam; otherwise this is a no-op and nothing is closed on disable. The registration
        // happens after every context is wired so every enabled placeholder group is reachable.
        Optional<PlaceholderApiSupport.Registration> registration = PlaceholderApiSupport.registerExpansion(
                plugin, placeholders, plugin.getPluginMeta().getVersion(), log);
        registration.ifPresent(open -> resources.onClose(open::close));
        return registration;
    }

    private static MigrationImportNode wireMigration(
            JavaPlugin plugin,
            ModuleRegistry registry,
            ConfigStore config,
            KernelPorts kernel,
            Persistence persistence,
            AuditChannel auditChannel,
            ImportTargets importTargets,
            Bus bus) {
        // The migration adapter is command-gated, not a steady-state feature context, so it is wired here in
        // the operator surface rather than registered in the feature-module registry. Its enable gate ships
        // disabled; an enabled module publishes a live /uxmess import, a disabled one a dormant command that
        // reports the importer off. Nothing runs at enable: the importer fires only on the command.
        MigrationModule module = new MigrationModule();
        MigrationImportService service = MigrationWiring.wire(
                plugin,
                persistence,
                config.scoped(module.id().configRoot()),
                config.scoped(ModuleId.of("economy").configRoot()),
                config.scoped(ModuleId.of("warps").configRoot()),
                config.scoped(ModuleId.of("playerwarps").configRoot()),
                kernel.scheduler(),
                kernel.log(),
                auditChannel,
                module.enabled(config),
                moduleEnabled(registry, config, "messaging")
                        ? Optional.of(config.scoped(ModuleId.of("messaging").configRoot()))
                        : Optional.empty(),
                importTargets,
                bus.publisher(),
                WorldScope.of(
                        NetworkConfig.from(config).enabled(), bus.publisher().serverId()));
        return new MigrationImportNode(service, kernel.messages());
    }

    private static List<HealthCheck> healthChecks(
            JavaPlugin plugin,
            ModuleRegistry registry,
            ConfigStore config,
            Persistence persistence,
            BusWiring.Wired bus,
            CloseableResources resources,
            BooleanSupplier placeholdersPublished,
            BooleanSupplier placeholdersCurrentForm,
            BooleanSupplier placeholderGroupsEnabled) {
        // Assembled after the modules are wired so the set reflects what is actually present: the database and
        // soft-depend probes always apply, the economy-provider ownership check only when economy is enabled.
        // The /uxmess doctor command runs each one off-tick (each is wrapped in HealthCheck.safe so a probe that
        // throws becomes a FAIL line rather than aborting the run).
        List<HealthCheck> checks = new ArrayList<>();
        checks.add(new DatabaseHealthCheck(persistence));
        checks.add(persistence.integrityCheck(new WorldFolders(plugin.getServer())::exists));
        if (economyEnabled(registry, config)) {
            checks.add(new EconomyProviderHealthCheck(plugin.getServer().getServicesManager(), plugin));
        }
        // The Redis probe reads the unified network.redis block from the plugin-wide config, not a per-module one.
        checks.add(new SoftDependencyHealthCheck(plugin.getServer().getPluginManager(), config));
        // Not an integration check: this one names plugins we deliberately do not talk to, whose command
        // names collide with ours. It is informational, so it never fails the doctor run.
        checks.add(new CommandConflictHealthCheck(plugin.getServer().getPluginManager()));
        // The bus line reads each carrier's live state (cheap volatile reads) so the operator sees whether frames
        // actually come back from the network, not just whether the bus is configured.
        checks.add(new BusTransportHealthCheck(bus.health()));
        // The cluster-peer line reads the in-memory roster the presence heartbeat feeds; only an enabled backend
        // has a roster, so the check is added only when the bus is enabled.
        bus.peers().ifPresent(peers -> checks.add(new ClusterPeersHealthCheck(peers)));
        // A name another backend shares silences sync without any other symptom, so it gets its own line.
        bus.duplicateServerNames().ifPresent(duplicates -> checks.add(new ServerNameHealthCheck(duplicates)));
        checks.add(new SchedulerHealthCheck());
        checks.add(new UpdateHealthCheck(UpdateCheckSettings.from(config).enabled()));
        checks.add(new ModuleCountHealthCheck(registry, config));
        // The two lines the estate asks of every doctor and this one did not have. The windows line reads the
        // supplier the custom-menus wiring publishes, which is set after this list is built and is read only when
        // an operator runs the command, so it is the live count rather than a number from boot.
        checks.add(new MenuFilesHealthCheck(plugin.getDataFolder().toPath().resolve("menus"), () -> {
            Supplier<List<String>> names = resources.menuNames();
            return names == null ? List.of() : names.get();
        }));
        // Presence is asked of the class that owns the soft depend and never of the plugin manager here.
        // A getPlugin check of our own would call a plugin that failed its own startup live.
        checks.add(new PlaceholderExpansionHealthCheck(
                placeholdersPublished,
                placeholdersCurrentForm,
                placeholderGroupsEnabled,
                PlaceholderApiSupport::isPresent));
        return List.copyOf(checks);
    }

    private static boolean economyEnabled(ModuleRegistry registry, ConfigStore config) {
        return moduleEnabled(registry, config, "economy");
    }

    private static boolean moduleEnabled(ModuleRegistry registry, ConfigStore config, String id) {
        return registry.byId(ModuleId.of(id))
                .map(module -> module.enabled(config))
                .orElse(false);
    }

    /**
     * The one IP-history capture, or null when neither of its two readers is enabled. It is kernel infrastructure
     * rather than one module's listener because moderation ({@code /alts}, {@code /seenip}, the STRICT ban fan-out)
     * and security (the per-address account cap, {@code /ipalts}) answer from the same rows: two captures meant two
     * schemas and a privacy claim on one side that the other contradicted. Addresses are tokenised under the same
     * server key-file the two-factor secrets are encrypted with, and the raw address is retained only while
     * moderation, its only consumer, is enabled.
     *
     * <p>The legacy moderation address rows are folded in off-thread on the first enable after the upgrade: SQL
     * alone could not tokenise them, so the migration left them for this.
     */
    private static @Nullable IpCapture wireIpHistory(
            JavaPlugin plugin,
            ModuleRegistry registry,
            ConfigStore config,
            Persistence persistence,
            KernelPorts kernel,
            CloseableResources resources) {
        boolean moderation = moduleEnabled(registry, config, "moderation");
        if (!moderation && !moduleEnabled(registry, config, "security")) {
            return null;
        }
        Path keyFile = plugin.getDataFolder().toPath().resolve("modules/security/secret.key");
        IpHashing tokens = new IpHashing(SecurityKeyFile.loadOrCreate(keyFile));
        RelayAddresses relays = RelayAddresses.of(config.getStringList("relay-addresses", List.of()), kernel.log());
        RelaySetup.report(plugin.getServer().getPluginManager(), relays, kernel.log());
        IpHistoryStore store = new RelayFilteredIpHistory(IpHistoryStores.jooq(persistence), tokens, relays);
        IpHistoryRecorder recorder =
                new IpHistoryRecorder(store, tokens, kernel.scheduler(), Clock.systemUTC(), moderation, relays);
        resources.addListener(recorder);
        kernel.scheduler().async(() -> {
            int moved = LegacyIpHistoryBackfill.run(persistence, tokens, moderation);
            if (moved > 0) {
                kernel.log().info("folded {} legacy address rows into the shared ip history", moved);
            }
        });
        return new IpCapture(store, tokens, recorder, relays);
    }

    /**
     * The kernel IP-history seam handed to the two contexts that read it. The store already leaves the relay addresses
     * out; the relays travel with it for the reads that see an address before any row does.
     */
    private record IpCapture(
            IpHistoryStore store, IpTokens tokens, IpHistoryRecorder recorder, RelayAddresses relays) {}

    private static PlaceholderContexts wireModules(
            JavaPlugin plugin,
            ModuleRegistry registry,
            ConfigStore config,
            KernelPorts kernel,
            AuditChannel auditChannel,
            QueryContexts queries,
            ActionContexts actions,
            ImportTargets importTargets,
            Persistence persistence,
            CloseableResources resources,
            Logger log,
            Bus bus,
            java.util.function.Supplier<java.util.Set<String>> livePeers,
            com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusHealth busHealth,
            Integrations hooks,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            AtomicReference<EconomyBackends> menuCurrencyBackends,
            AtomicReference<TextInput> menuTextInputRef,
            Function<com.uxplima.uxmessentials.shared.domain.PlayerRef, Locale> languages,
            NetworkPresence presence,
            com.uxplima.uxmessentials.shared.application.networkpresence.TrackNetworkPresence presenceTrack,
            Optional<com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims> networkClaims,
            CachingPlayerNameIndex nameIndex) {
        // teleport is wired before homes/warps (registry order is dependency-first), so its engine is
        // captured and handed to the contexts that delegate teleport execution to it.
        // The cross-server hop every teleport kind shares, built before any of them wires so each registers its
        // resolver into the one registry the single join listener reads. A kind whose cross-server switch is off
        // registers nothing, and with none registered a join does no hop work.
        CrossServerHops hops = HopWiring.wire(
                plugin, config, kernel, persistence, bus.publisher().serverId());
        resources.addListener(hops.arrivalListener());
        NetworkConfig network =
                NetworkConfig.from(config, problem -> kernel.log().warn("event=network_config_problem {}", problem));
        ContextLinks links = new ContextLinks(auditChannel, queries, actions, presence, hops, importTargets, network);
        links.networkClaims = networkClaims;
        links.dailyRewards = networkClaims.map(claims -> ClaimLedgers.dailyRewards(persistence));
        links.claimLedger = ClaimLedgers.claims(persistence);
        links.kitResets = ClaimLedgers.kitResets(persistence);
        // A line for a player who is not online here, such as being paid, is kept in the shared database and shown
        // when they are next online: at once on the server they are on, which the keep announces, or as they join.
        // A player away for long, or sent a flood of lines, holds only so many and only for so long.
        KeptNoticeSettings noticeSettings = KeptNoticeSettings.from(config, kernel.log());
        PendingPlayerNotices keptNotices =
                PlayerNoticeStores.pending(persistence, kernel.log(), noticeSettings.keptPerPlayer());
        DeferredPlayerNotices notices = new DeferredPlayerNotices(
                NoticeSync.pending(keptNotices, bus.publisher(), kernel.log()),
                kernel.playerLookup(),
                new Notifier(kernel.messages(), kernel.messageSink()),
                kernel.scheduler(),
                kernel.log(),
                Clock.systemUTC(),
                noticeSettings.shownAtOnce());
        AutoCloseable noticeSweep = new KeptNoticeSweep(
                        keptNotices, noticeSettings.keepFor(), kernel.scheduler(), Clock.systemUTC(), kernel.log())
                .start();
        resources.onClose(() -> {
            try {
                noticeSweep.close();
            } catch (Exception closeFailure) {
                kernel.log().warn("event=notice_sweep_close_failed detail={}", closeFailure.toString());
            }
        });
        bus.registry().register(NoticeSync.listener(notices::deliver, kernel.playerLookup(), kernel.scheduler()));
        resources.addListener(new KeptNoticeJoinListener(notices, kernel.scheduler()));
        links.playerNotices = notices;
        links.livePeers = livePeers;
        links.nameIndex = nameIndex;
        links.proxyAnswering = () -> busHealth
                .proxy()
                .map(link -> link.answeredWithin(System.currentTimeMillis(), busHealth.answerWindow()))
                .orElse(false);
        links.networked = NetworkConfig.from(config).enabled();
        // Who is online on the other backends, as far as a viewer may see them, for every list, picker and suggestion
        // that names the players online. The see level is a permission read, the same with the vanish module off.
        links.visibleNetwork = com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.of(
                new com.uxplima.uxmessentials.shared.application.networkpresence.NetworkPlayers(
                        presence, kernel.playerLookup()::nameCase),
                new com.uxplima.uxmessentials.vanish.adapter.outbound.BukkitVanishLevelResolver()::seeLevel);
        com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions.network(links.visibleNetwork);
        resources.onClose(() -> com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions.network(
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.NONE));
        // What the other backends need to list this backend's players: how deep each is vanished and whether they are
        // staff. Read as each player joins, when vanish or LuckPerms says it changed, and with every heartbeat.
        Server server = plugin.getServer();
        presenceTrack.readTraitsWith(player -> presenceTraits(server, links, player));
        if (com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess.isPresent(server)) {
            com.uxplima.uxmessentials.shared.adapter.inbound.networkpresence.LuckPermsPresenceTraits.watch(
                    plugin, kernel.scheduler(), presenceTrack);
        }
        links.presenceTrack = presenceTrack;
        // Whether a joining player is new to the whole network, read during the login from the shared name index.
        links.firstJoins = new com.uxplima.uxmessentials.shared.application.FirstJoins(
                PlayerNameRepositories.known(persistence), kernel.log());
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.lookup.FirstJoinListener(
                links.firstJoins, links.networked, kernel.playerLookup()::isOnline));
        // Install uxmLib's single menu listener once, before any GUI-using module (vaults, itemworld) wires,
        // and tear it down on disable so a reload re-installs cleanly (the static install state is reset).
        Guis.install(plugin);
        resources.onClose(Guis::uninstall);
        // One anvil-input listener shared by every GUI-using context's create/rename prompts. Installed once here
        // (before any module wires) and torn down on disable; sessions are keyed per player and a player has at most
        // one anvil open, so a single installed instance is safe and avoids per-module listeners that never fire when
        // a module forgets to install its own.
        com.uxplima.uxmlib.gui.anvil.AnvilInput anvil = new com.uxplima.uxmlib.gui.anvil.AnvilInput(plugin);
        anvil.install();
        resources.onClose(anvil::uninstall);
        // The unified text-input seam: one entry point every GUI uses to capture a line of text, with the operator
        // choosing anvil-or-chat per input point in text-input.conf. It wraps the shared anvil above as one backend
        // and installs a single shared chat listener as the other, replacing the per-context chat-prompt listeners.
        // The Bedrock detector and screen are the same instances the Menus façade holds (captured on resources in
        // wire()); a Bedrock viewer's prompt renders as a Cumulus CustomForm instead. Both fall back to the no-ops if
        // wiring has not captured them, so a Java-only server always gets the anvil/chat path.
        BedrockDetector resolvedBedrock = resources.bedrock();
        BedrockScreen resolvedScreen = resources.bedrockScreen();
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                plugin.getDataFolder().toPath(),
                anvil,
                new GuiText(kernel.messages()),
                new PaperScheduler(plugin),
                EngineLog.of(kernel.log()),
                resolvedBedrock == null ? BedrockDetector.NONE : resolvedBedrock,
                resolvedScreen == null ? BedrockScreen.NONE : resolvedScreen);
        resources.onClose(input.uninstall());
        resources.addReloadTask(ReloadTask.kernel(
                "text-input", input.settings()::reload, "input modes and cancel keywords re-read from disk"));
        TextInput textInput = input.textInput();
        // Hand the just-built seam to the menu listener's deferred reference so an input: menu step can prompt. Set
        // here, on enable, before any menu can be clicked. The listener was constructed earlier (it installs before
        // the modules wire), so this late-init is what closes the ordering gap between the two.
        menuTextInputRef.set(textInput);
        // The security prompts carry a PIN or a code, so they get their own door onto the same seam: one that refuses
        // the chat mode, because a chat line can reach chat loggers before any capture sees it.
        links.securityEntryInput = new com.uxplima.uxmessentials.security.adapter.SecureEntryInput(
                textInput,
                input.settings(),
                anvil,
                new GuiText(kernel.messages()),
                resolvedBedrock == null ? BedrockDetector.NONE : resolvedBedrock,
                resolvedScreen == null ? BedrockScreen.NONE : resolvedScreen,
                kernel.scheduler(),
                kernel.log());
        // The one shared target picker. It is infrastructure rather than a module's own screen (moderation's
        // sanction flows and the /eco admin GUI both open it), so it is built and registered with the engine here,
        // once, and handed to those modules through the links bag. Two instances would each try to claim the same
        // spec and binding ids.
        links.playerPicker = new com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView(
                menus,
                kernel.scheduler(),
                textInput,
                plugin.getServer(),
                kernel.messages(),
                kernel.messageSink(),
                links.visibleNetwork);
        links.playerPicker.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        // The browse-menu layout loader resolves modules/<m>/gui/<name>.conf disk-first then bundled; built once
        // here with the data folder so every GUI-using context loads its layout the same way.
        GuiLayouts guiLayouts = new GuiLayouts(plugin.getDataFolder().toPath(), kernel.log());
        // Which claim plugins to consult and how to fold their answers is a server-wide choice read once from the
        // root config.conf, then handed to every context whose region gate consults claimed land (homes, teleport,
        // poses) so all three see the same provider set.
        ClaimProvidersConfig claimProviders = LibraryClaims.read(config, kernel.log());
        // The one join capture behind /alts, /seenip and /ipalts, built before the modules wire so both readers
        // observe the same recorder. Null when neither moderation nor security is enabled: nothing is recorded.
        IpCapture ipCapture = wireIpHistory(plugin, registry, config, persistence, kernel, resources);
        // Which modules truly came up, recorded as each one wires rather than read off the registry: a module can
        // be enabled in the config and still never wire (a capability check it fails, an isolated start that
        // threw), and the module_<id> family has to answer with what the server is actually running.
        Set<String> wiredModules = new HashSet<>();
        loadModulesIsolated(registry.enabledModules(config), resources, log, module -> {
            ConfigStore moduleConfig = config.scoped(module.id().configRoot());
            ModuleContext ctx = new ModuleContext(module.id(), moduleConfig, kernel);
            if (skippedByCapability(module, ctx, log)) {
                return;
            }
            startModule(module, ctx, resources, log);
            wiredModules.add(module.id().value());
            wireAdapters(
                    plugin,
                    module,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    hooks,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings,
                    menuCurrencyBackends,
                    claimProviders,
                    ipCapture);
        });
        wireBoards(plugin, config, kernel, persistence, resources, links);
        // The server-metrics seam belongs to no feature context, it reads Bukkit/JVM globals, so it is wired
        // unconditionally here, after the modules, with the plugin-enable timestamp so its uptime is measured
        // from this enable (a reload restarts it) rather than the whole JVM's age.
        links.placeholders.serverMetrics(new BukkitServerMetrics(plugin.getServer(), Instant.now()));
        // The name lookup belongs to no context either: it is what turns the name in %uxm_essentials_p_<name>_<key>%
        // into an account, through the same kernel port every command resolves a name with.
        links.placeholders.players(kernel.playerLookup());
        // The words of the leaderboard placeholders (nobody, none, the time to a reset) come from the reader's own
        // catalogue, as text: a placeholder lands in holograms and scoreboards that draw their own colours.
        links.placeholders.boardWords(
                kernel.messages(),
                line -> net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .stripTags(line));
        // The account facts (ping, first join, playtime, the item in hand) are the server's own, not any
        // module's, so they are wired here too and keep answering with every feature switched off.
        links.placeholders.playerFacts(new BukkitPlayerFacts(plugin.getServer(), languages));
        // The generic cooldown family reads the same kernel gate every command-control rule stamps, so a label an
        // operator invented is readable from a scoreboard without the plugin knowing about it in advance.
        links.placeholders.cooldowns(kernel.cooldowns());
        // The relational keys read across two players. Vanish visibility is the same gate messaging resolves a
        // target through, built here from the one vanish authority; with vanish disabled the seam stays absent and
        // "can see" answers yes, which is what a server without vanish means.
        if (links.vanishStore != null && links.vanishLevelResolver != null && links.vanishNetwork != null) {
            links.placeholders.visibility(new AuthorityVanishVisibility(
                    links.vanishStore,
                    links.vanishNetwork,
                    links.vanishLevelResolver,
                    kernel.playerLookup()::isOnline));
        }
        if (links.tradeSessions != null) {
            links.placeholders.trade(new SessionsTradePlaceholders(links.tradeSessions));
        }
        // The menu-engine source seam belongs to no feature context either. It reads the always-present engine's
        // own runtime state (whether the requester is in a menu, which one, its page/rows, and a typed argument) so
        // scoreboards and tab can read %uxm_essentials_menu_*%. Wired unconditionally over the same Menus façade the
        // modules opened their menus through.
        links.placeholders.menu(new MenusMenuPlaceholders(menus));
        // Whether a module is on is a question about the server, not about any one context, and it is most useful
        // exactly when the answer is no: an operator's own template reads it to hide a line rather than print a
        // dash at every player. Wired last, from what the loop above recorded.
        links.placeholders.modules(new RegistryModulesPlaceholders(wiredModules));
        // Registered after every module, so it runs before any of them stops: a hop this backend claimed and has not
        // moved yet is refunded while the economies that pay it back are still up.
        resources.onClose(hops::stopArrivals);
        return links.placeholders.build();
    }

    /**
     * Stand up the leaderboards the modules defined: the store over the plugin's own database, the presence listener
     * that loads a player's scores as they log in, and the timer that reads the boards. Nothing when no module that
     * ranks anything is on.
     */
    private static void wireBoards(
            JavaPlugin plugin,
            ConfigStore config,
            KernelPorts kernel,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links) {
        // A HUD line draws the board head tags as soon as the boards below answer them.
        com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText.useBoardHeads(links.boards.heads());
        com.uxplima.uxmlib.board.BoardSettings settings =
                com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardConfig.read(config);
        var messages = kernel.messages();
        var text = new com.uxplima.uxmessentials.shared.adapter.outbound.board.EssentialsBoardText(
                (reader, key, values) -> net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .stripTags(messages.resolve(
                                reader == null
                                        ? com.uxplima.uxmessentials.shared.domain.PlayerRef.system("server")
                                        : new com.uxplima.uxmessentials.shared.domain.PlayerRef(reader, "reader"),
                                key,
                                values)),
                links.boards.shows());
        var built = links.boards.build(
                persistence.database(),
                persistence.table("board"),
                persistence.table("board_name"),
                () -> settings,
                text,
                kernel.scheduler()::async,
                player -> {
                    String name = plugin.getServer().getOfflinePlayer(player).getName();
                    return name == null ? player.toString() : name;
                },
                plugin.getLogger());
        if (built.isEmpty()) {
            return;
        }
        var boards = built.get();
        resources.addListener(boards.presence());
        boards.presence().loadOnline(plugin.getServer().getOnlinePlayers(), kernel.scheduler()::async);
        // An offline-mode or Bedrock player's head is drawn from their skin, which a line drawn on a server thread
        // reads from memory: a player here is held as they join, a holder elsewhere is read from the skin store
        // after each refresh, on the same async lane.
        var skins = links.boards.skins();
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardSkinListener(skins));
        for (org.bukkit.entity.Player online : plugin.getServer().getOnlinePlayers()) {
            kernel.scheduler()
                    .onEntity(
                            com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(online),
                            () -> skins.arrived(online.getUniqueId(), HeadTextures.worn(online.getPlayerProfile())));
        }
        com.uxplima.uxmlib.scheduler.TaskHandle refresh = new PaperScheduler(plugin)
                .asyncTimer(java.time.Duration.ZERO, settings.refresh(), task -> {
                    boards.leaderboard().refresh();
                    skins.warm(
                            com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardSkins.shownOn(
                                    boards.leaderboard(), settings.size()),
                            account -> links.storedSkins.of(account));
                });
        resources.onClose(refresh::cancel);
        resources.onClose(links.boards::close);
        links.placeholders.boardAnswers(boards.answers());
        kernel.log().info("event=boards_ready boards={}", String.join(",", links.boards.words()));
    }

    /**
     * The earned and spent boards: money that came into or left a wallet in the default currency, counted in hundredths.
     * An admin change, a transfer between players, a banknote and a refund are marked as not counted where they are
     * made, so these rank what players earned by playing and spent on the server.
     */
    private static void wireMoneyBoards(
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            com.uxplima.uxmessentials.economy.domain.Currency currency) {
        java.util.function.LongFunction<String> show =
                cents -> com.uxplima.uxmessentials.economy.application.MoneyFormat.withSymbol(
                        com.uxplima.uxmessentials.economy.domain.Money.of(
                                currency, java.math.BigDecimal.valueOf(cents, 2)));
        links.boards.define(com.uxplima.uxmlib.board.Board.counter("earned"), show);
        links.boards.define(com.uxplima.uxmlib.board.Board.counter("spent"), show);
        subscribeUntilClose(ctx, resources, event -> {
            if (event instanceof com.uxplima.uxmessentials.economy.domain.event.WalletCredited credited
                    && credited.counted()
                    && credited.amount().currency().equals(currency)) {
                links.boards.add(credited.owner().uuid(), "earned", cents(credited.amount()));
            } else if (event instanceof com.uxplima.uxmessentials.economy.domain.event.WalletDebited debited
                    && debited.counted()
                    && debited.amount().currency().equals(currency)) {
                links.boards.add(debited.owner().uuid(), "spent", cents(debited.amount()));
            }
        });
    }

    /** An amount in hundredths, the unit the money boards count in; a part of a hundredth is dropped. */
    private static long cents(com.uxplima.uxmessentials.economy.domain.Money money) {
        return money.amount().movePointRight(2).longValue();
    }

    /** Hear every domain event the plugin publishes until the plugin stops. */
    private static void subscribeUntilClose(
            ModuleContext ctx,
            CloseableResources resources,
            java.util.function.Consumer<com.uxplima.uxmessentials.shared.domain.DomainEvent> listener) {
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
        events.subscribe(listener);
        resources.onClose(() -> events.unsubscribe(listener));
    }

    private static void wireAdapters(
            JavaPlugin plugin,
            FeatureModule module,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            Integrations hooks,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            AtomicReference<EconomyBackends> menuCurrencyBackends,
            ClaimProvidersConfig claimProviders,
            @Nullable IpCapture ipCapture) {
        // The bukkit-side adapters of each context are wired here once the context's pure module has
        // started. teleport builds its durable jOOQ spawn directory over persistence.dsl(); homes builds
        // its jOOQ repository the same way and delegates execution to the captured teleport engine.
        if (module.id().equals(ModuleId.of("teleport"))) {
            wireTeleport(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    menus,
                    menuBindings,
                    claimProviders);
        } else if (module.id().equals(ModuleId.of("worlds"))) {
            wireWorlds(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("homes"))) {
            wireHomes(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings,
                    claimProviders);
        } else if (module.id().equals(ModuleId.of("economy"))) {
            wireEconomy(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    hooks,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings,
                    menuCurrencyBackends);
        } else if (module.id().equals(ModuleId.of("warps"))) {
            wireWarps(ctx, persistence, resources, links, bus, guiLayouts, guiRegistry, textInput, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("kits"))) {
            wireKits(plugin, ctx, resources, links, guiLayouts, guiRegistry, textInput, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("playerstate"))) {
            wirePlayerstate(plugin, ctx, persistence, resources, links, guiLayouts, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("messaging"))) {
            wireMessaging(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("vanish"))) {
            wireVanish(plugin, ctx, persistence, resources, links, bus);
        } else if (module.id().equals(ModuleId.of("presence"))) {
            wirePresence(plugin, ctx, persistence, resources, links, bus, guiLayouts, guiRegistry, menus);
        } else if (module.id().equals(ModuleId.of("moderation"))) {
            wireModeration(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings,
                    Objects.requireNonNull(ipCapture, "ipCapture"));
        } else if (module.id().equals(ModuleId.of("itemworld"))) {
            wireItemworld(plugin, ctx, resources, links, guiLayouts, guiRegistry, textInput, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("vaults"))) {
            wireVaults(plugin, ctx, persistence, resources, bus, links, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("communication"))) {
            wireCommunication(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("holograms"))) {
            wireHolograms(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("playerwarps"))) {
            wirePlayerwarps(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("scoreboard"))) {
            wireScoreboard(plugin, ctx, resources, links, guiLayouts, guiRegistry, menus);
        } else if (module.id().equals(ModuleId.of("tablist"))) {
            wireTablist(plugin, ctx, resources, links);
        } else if (module.id().equals(ModuleId.of("bossbar"))) {
            wireBossBar(plugin, ctx, resources, links);
        } else if (module.id().equals(ModuleId.of("vote"))) {
            wireVote(plugin, ctx, persistence, resources, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("nametags"))) {
            wireNametags(plugin, ctx, resources, links);
        } else if (module.id().equals(ModuleId.of("staff"))) {
            wireStaff(plugin, ctx, persistence, resources, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("npc"))) {
            wireNpc(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    guiLayouts,
                    guiRegistry,
                    textInput,
                    menus,
                    menuBindings);
        } else if (module.id().equals(ModuleId.of("custommenus"))) {
            wireCustomMenus(plugin, ctx, resources, guiLayouts, guiRegistry, textInput, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("customcommands"))) {
            wireCustomCommands(plugin, ctx, resources, menus, textInput);
        } else if (module.id().equals(ModuleId.of("poses"))) {
            wirePoses(plugin, ctx, resources, links, guiLayouts, guiRegistry, menus, claimProviders);
        } else if (module.id().equals(ModuleId.of("survival"))) {
            wireSurvival(plugin, ctx, resources, links, guiLayouts, guiRegistry, menus);
        } else if (module.id().equals(ModuleId.of("ranks"))) {
            wireRanks(plugin, ctx, persistence, resources, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("trade"))) {
            wireTrade(plugin, ctx, persistence, resources, textInput, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("security"))) {
            wireSecurity(
                    plugin,
                    ctx,
                    persistence,
                    resources,
                    links,
                    bus,
                    menus,
                    menuBindings,
                    Objects.requireNonNull(ipCapture, "ipCapture"));
        } else if (module.id().equals(ModuleId.of("commandcontrol"))) {
            wireCommandControl(plugin, ctx, resources, links);
        } else if (module.id().equals(ModuleId.of("villagers"))) {
            wireVillagers(plugin, ctx, resources, links, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("invrollback"))) {
            wireInvrollback(plugin, ctx, persistence, resources, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("guard"))) {
            wireGuard(plugin, ctx, persistence, resources, links, bus, guiRegistry, menus, menuBindings);
        } else if (module.id().equals(ModuleId.of("servertweaks"))) {
            wireServerTweaks(plugin, ctx, resources, links);
        } else if (module.id().equals(ModuleId.of("skin"))) {
            wireSkin(plugin, ctx, persistence, resources, links, bus);
        }
    }

    private static void wireSkin(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus) {
        // skin builds its jOOQ repository over persistence.dsl() and registers the /skin command plus the pre-login
        // listener that dresses a joining player before their entity exists (no respawn, no re-send, no flicker).
        // Every lookup that leaves the server - a name at Mojang, an image at MineSkin, a Bedrock skin at the Geyser
        // endpoint - runs on the async pool through the Scheduler port, and the login path waits on it only for the
        // configured timeout, so a slow or missing service lets the player in undressed rather than costing them the
        // login. Floodgate is soft: the xuid comes through the already-resolved BedrockDetector, so a Java-only server
        // never names it. The listener stops dressing anybody through the Wired stop hook, so a disable or reload
        // strands no lookup against a live connection; a disabled module wires none of this.
        SkinWiring.Wired wired = SkinWiring.wire(
                ctx,
                persistence,
                plugin.getServer(),
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE),
                plugin.getDataFolder().toPath(),
                bus,
                links.boards.skins()::wears);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.onClose(wired.stop());
        ProxyBedrock proxyBedrock = resources.proxyBedrock();
        if (proxyBedrock != null) {
            proxyBedrock.onArrival(wired.bedrockArrived());
        }
        // The published read is the player's own choice rather than the texture they wear: the blob means nothing
        // outside a client, while the source is what a consumer can act on. Same cached store /skin info reads.
        links.queries.register(
                UxmSkinQuery.class,
                new SkinQueries(wired.repository(), ctx.kernel().scheduler()));
        // A HUD that shows what somebody chose reads the same cache, so a scoreboard refresh costs no query.
        links.placeholders.skin(new RepositorySkinPlaceholders(wired.repository()));
        // A head drawn by /skull wears the stored skin, as its owner does on joining.
        links.storedSkins = account -> wired.repository().find(account).map(PlayerSkin::texture);
        resources.onClose(() -> links.storedSkins = HeadTextures.StoredSkins.none());
    }

    private static void wireServerTweaks(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        // servertweaks is a grab-bag of small server/infra tweaks, each gated by its own switch (both default off), so
        // the wiring registers only the effects an operator has opted into. When f3-brand is on, a join listener
        // re-sends the configured brand over the minecraft:brand channel so it shows on F3; when console-filter is on,
        // a Log4j2 filter is attached to the root logger to drop exactly the configured console spam. The context
        // persists nothing (each effect is a live side effect on the running server) and its stop hook unwinds every
        // one (unregister the channel, detach the filter) so a disable or reload leaves the server as it was found. A
        // disabled module wires none of this.
        ServerTweaksWiring.Wired wired = ServerTweaksWiring.wire(plugin, ctx);
        wired.listeners().forEach(resources::addListener);
        // The brand this server reports is the module's one publicly interesting value, and an operator usually
        // wants a scoreboard or a join line to repeat it rather than restate it in two places.
        links.placeholders.serverTweaks(new ConfigServerTweaksPlaceholders(
                ServerTweaksConfig.from(ctx.config()).f3Brand()));
        resources.onClose(wired::stop);
    }

    private static void wireGuard(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // guard is region protection on its own engine: the jOOQ store over persistence.dsl() (the guard tables ship
        // in the V88 baseline), an immutable snapshot every protection listener reads without locking, listener
        // families registered only while some rule needs them, the movement tracker that applies region behaviours,
        // the /guard command, cross-server sync over the bus and the public queries. Region enter, exit and interval
        // actions run through the same click action engine NPCs and holograms use. The stop hook unregisters every
        // listener, removes border displays and puts back what behaviours changed on online players.
        KernelPorts kernel = ctx.kernel();
        com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner commandRunner =
                new com.uxplima.uxmessentials.shared.adapter.outbound.action.FilteredClickCommandRunner(
                        new BukkitClickCommandRunner(),
                        com.uxplima.uxmessentials.shared.adapter.outbound.action.BlockedCommands.of(List.of()),
                        kernel.log());
        com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner actionRunner =
                new com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickActionRunner(
                        commandRunner,
                        new BukkitServerConnector(plugin, kernel.log()),
                        kernel.scheduler(),
                        kernel.permissions(),
                        Optional.empty(),
                        kernel.messages(),
                        com.uxplima.uxmessentials.guard.domain.GuardMessageKey.DENY,
                        com.uxplima.uxmlib.item.SerializedItems::decode,
                        kernel.log(),
                        Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        com.uxplima.uxmessentials.shared.application.port.Logger audit = links.auditChannel.logger();
        GuardWiring.Wired wired = GuardWiring.wire(
                plugin,
                ctx,
                persistence,
                bus,
                actionRunner,
                line -> audit.info(line),
                menus,
                menuBindings,
                id -> links.queries
                        .find(com.uxplima.uxmessentials.api.query.UxmPlayerStateQuery.class)
                        .flatMap(q -> q.of(id))
                        .map(com.uxplima.uxmessentials.api.view.UxmPlayerState::godMode));
        resources.addCommand(wired.command());
        resources.onClose(wired.stop());
        // The /uxmess gui hub tile opens what /guard menu opens.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "guard",
                com.uxplima.uxmessentials.guard.domain.GuardMessageKey.GUI_HUB_TILE,
                Material.BRICKS,
                ContentPermissions.GUARD_MENU,
                (player, viewer) -> wired.openMenu().accept(player)));
        GuardQueries queries = new GuardQueries(wired.service());
        links.queries.register(UxmRegionsQuery.class, queries);
        links.queries.register(com.uxplima.uxmessentials.api.query.UxmGuardQuery.class, queries);
        links.placeholders.regions(new GuardRegionsPlaceholders(
                plugin.getServer(), wired.service(), ctx.kernel().playerLookup()));
    }

    private static void wireInvrollback(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // invrollback builds its jOOQ SnapshotRepository over persistence.dsl() and registers the death/logout
        // capture listener, the read-only snapshot-preview listener, and the /invrestore staff command. A capture
        // reads the player's inventory on the tick thread, serializes it there, and hops the DB write off the tick
        // thread through the Scheduler.async port (Folia-safe); the table is bounded per player at write time
        // (deleteBeyondCount) and by age on a scheduled off-tick sweep (deleteOlderThan). /invrestore opens the
        // engine-backed snapshot list; selecting one previews it (a spec whose items sit in a read-only content
        // region) and a restore
        // safety-snapshots the pre-restore inventory before overwriting the target's live inventory. The only runtime
        // state is the repeating retention sweep, cancelled through the Wired stop hook so a disable/reload strands no
        // scheduled work; a disabled module wires none of this.
        InvrollbackWiring.Wired wired = InvrollbackWiring.wire(
                ctx,
                persistence,
                bus,
                menus,
                menuBindings,
                plugin.getDataFolder().toPath());
        wired.listeners().forEach(resources::addListener);
        wired.commands().forEach(resources::addCommand);
        resources.onClose(wired.stop());
        // The published restore runs the same three-hop flow the GUI button does, safety copy and all, so a plugin
        // cannot overwrite an inventory in a way staff could not then undo.
        links.queries.register(
                UxmInvRollbackQuery.class,
                new InvRollbackQueries(wired.repository(), ctx.kernel().scheduler()));
        links.actions.register(
                UxmInvRollbackActions.class,
                source -> new InvRollbackActions(wired.restorer(), ctx.kernel().playerLookup()));
        // When this enable last snapshotted the player, read off the capture listener's own record rather than the
        // snapshot table, so a staff HUD line never turns into a query.
        links.placeholders.invrollback(wired.placeholders());
        // A snapshot list is always one player's, so the hub tile asks for the player first and then opens the list
        // /invrestore <player> opens, under the same node.
        guiRegistry.register(new ManagementGuiEntry(
                "invrollback",
                com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey.INVROLLBACK_GUI_HUB_TILE,
                Material.RECOVERY_COMPASS,
                EnforcementPermissions.INVROLLBACK_RESTORE,
                PickPlayerTile.opener(
                        Objects.requireNonNull(links.playerPicker, "playerPicker"),
                        com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey.INVROLLBACK_GUI_PICK_TITLE,
                        ctx.kernel().playerLookup(),
                        (player, viewer, target) -> wired.listView().open(viewer, target))));
    }

    private static void wireVillagers(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // villagers persists nothing relational: the last-restock stamp, the disable flag, and the manager's custom
        // recipe set are all PDC state on the villager entity, and the config is read once into an immutable snapshot.
        // Each feature wires only when its config switch is on, the trade listener under infinite/instant restock, the
        // restock sweep under the restock timer, the /villager manager command + its menu-engine window + the
        // load-time recipe reapply under trade-manager, and the click-to-trade listener under click-to-trade, while the
        // disable-trades listener always registers so it can honour the per-villager flag the manager sets. The sweep's
        // repeating task is cancelled and any open manager window drained on module stop through the Wired stop hook so
        // a disable strands no scheduled work and loses no edit.
        VillagersWiring.Wired wired = VillagersWiring.wire(
                ctx,
                plugin.getServer(),
                menus,
                menuBindings,
                plugin.getDataFolder().toPath());
        wired.listeners().forEach(resources::addListener);
        wired.commands().forEach(resources::addCommand);
        // The manager edits one villager, so the hub tile opens it on the villager in reach, as /villager manager
        // does, and is offered only while the trade manager is switched on.
        java.util.function.Consumer<org.bukkit.entity.Player> openManager = wired.openManager();
        if (openManager != null) {
            guiRegistry.register(new ManagementGuiEntry(
                    "villagers",
                    com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey.VILLAGERS_MANAGER_HUB_TILE,
                    Material.VILLAGER_SPAWN_EGG,
                    ContentPermissions.VILLAGERS_MANAGER,
                    (player, viewer) -> openManager.accept(player)));
        }
        // Present only when the follow sub-feature wired: with nothing able to follow, there is nothing to count.
        VillagersPlaceholders villagers = wired.placeholders();
        if (villagers != null) {
            links.placeholders.villagers(villagers);
        }
        resources.onClose(wired.stop());
    }

    private static void wireSecurity(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            Menus menus,
            MenuBindings menuBindings,
            IpCapture ipCapture) {
        // security stands up the DB-backed two-factor store (the PIN hashed, the TOTP secret AES-encrypted under a
        // key-file kept beside the module's config) and publishes the /2fa and /pin enrolment verbs over the shared
        // persistence DSL (through the security persistence factory, so no jOOQ type reaches this layer). It also
        // wires the join-verification freeze: an enrolled player on an untrusted device is frozen and made to prove a
        // factor
        // through the keypad GUI (or the TOTP text prompt) before they can act, with a device-trust store and a
        // failure lockout. The transient freeze/enrolment state is cleared and every keypad closed on stop, so a
        // disable or reload leaves no residual secret and no locked player.
        // The lockout escalation goes through moderation's own tempban when that module is enabled, so it lands in
        // the same ban table, history and staff broadcast as every other ban; with moderation off it binds to NONE
        // and the lockout stays the module's own record.
        LockoutBan lockoutBan = links.securityLockoutBan == null
                ? LockoutBan.NONE
                : new ModerationLockoutBan(
                        links.securityLockoutBan,
                        CommandFeedback.refOf(plugin.getServer().getConsoleSender()));
        // The optional post-verify transfer reuses the one proxy channel the menu connect action already built; a
        // hot-reload that reaches this wiring before that substrate exists builds its own over the same channel, so
        // the transfer works either way and degrades to a logged no-op with no proxy in front.
        ServerConnector resolvedProxy = resources.serverConnector();
        ServerConnector proxy = resolvedProxy != null
                ? resolvedProxy
                : new BukkitServerConnector(plugin, ctx.kernel().log());
        SecurityWiring.Wired wired = SecurityWiring.wire(
                plugin,
                ctx,
                persistence,
                Objects.requireNonNull(links.securityEntryInput, "securityEntryInput"),
                menus,
                menuBindings,
                lockoutBan,
                proxy,
                ipCapture.store(),
                ipCapture.tokens(),
                ipCapture.recorder(),
                ipCapture.relays(),
                new SecurityWiring.Network(links.networked, bus, links.presence, links.proxyAnswering));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.worldPhase().run("security holding area", wired.holdingArea()::warmUp);
        resources.onClose(wired::stop);
        // The read reports the shape of a registration and never its material, and the two writes both go in the
        // safe direction: make somebody prove themselves again, or let somebody back in early.
        links.queries.register(
                UxmSecurityQuery.class,
                new SecurityQueries(
                        wired.repository(), wired.limiter(), ctx.kernel().scheduler(), wired.clock()));
        links.actions.register(
                UxmSecurityActions.class,
                source -> new SecurityActions(
                        wired.forceReverification(),
                        wired.limiter(),
                        ctx.kernel().scheduler()));
        // Only the in-memory challenge state is exposed to placeholders. What factors an account has enrolled is a
        // database row, and a scoreboard refreshing every second must never become a query.
        links.placeholders.security(new SessionSecurityPlaceholders(
                wired.sessions(),
                SecurityConfig.from(ctx.config()).joinVerification().enabled()));
        // The allowed-operators list is the one security setting a reload applies: it is a plain list, swapped whole,
        // and the sweep that holds online operators to it reads whichever list is in force.
        OperatorLock operators = new OperatorLock(
                plugin.getServer(),
                ctx.kernel().scheduler(),
                ctx.kernel().messages(),
                ctx.kernel().messageSink(),
                ctx.kernel().log(),
                ctx.kernel().playerLookup()::nameCase,
                SecurityConfig.AllowedOperators.from(ctx.config()).list());
        resources.addListener(new OperatorLockListener(operators));
        AutoCloseable sweep = operators.startSweep();
        resources.onClose(() -> {
            try {
                sweep.close();
            } catch (Exception closeFailure) {
                ctx.kernel().log().warn("event=operator_sweep_close_failed detail={}", closeFailure.toString());
            }
        });
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(),
                () -> operators.replace(
                        SecurityConfig.AllowedOperators.from(ctx.config()).list()),
                "allowed operators re-read; the other security settings wait for a restart"));
    }

    private static void wireCommandControl(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        // commandcontrol persists nothing: the whitelist/blacklist rule set, the plugin-hide policy and the language
        // words are derived from the module's config into one immutable snapshot that a reload swaps whole. The gate
        // listener consults it on PlayerCommandPreprocessEvent and, on deny, cancels the command and sends the
        // configured deny line; the visibility listener scrubs the sent command list, tab completion, and the
        // scrub-help output so disallowed and hidden commands stay invisible. Both read the player's group (LuckPerms
        // when installed, empty otherwise) and permission facts. There is no runtime state to drain on stop:
        // unregistering the listeners is enough.
        CommandControlWiring.Wired wired = CommandControlWiring.wire(plugin.getServer(), ctx);
        wired.listeners().forEach(resources::addListener);
        // The published check answers from the same rules and the same facts the gate uses, so a plugin hiding a
        // button agrees with what happens when the player types the command instead of guessing alongside it.
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmCommandControlQuery.class,
                new com.uxplima.uxmessentials.commandcontrol.adapter.outbound.api.CommandControlQueries(
                        wired.state(),
                        wired.groups(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // The same check, readable from a menu requirement or a HUD line: a button hidden by the placeholder and a
        // command refused by the gate are then the same decision rather than two that drift apart.
        links.placeholders.commandControl(
                new RulesCommandControlPlaceholders(plugin.getServer(), wired.state(), wired.groups()));
        resources.addReloadTask(
                ReloadTask.forModule(
                        ctx.moduleId(),
                        wired.reload(),
                        "command lists, plugin-hide and language words re-read; command lists resent (the channel hider waits for a restart)"));
    }

    private static void wireTrade(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            TextInput textInput,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // A live same-server trade is transient in-memory state (the TradeSessions registry and its per-trade
        // TradeExchange); the one thing trade stores is the stacks it could not hand to a player who was gone, kept in
        // trade_item_returns for their next join. The config is read once into an immutable snapshot. The window view
        // and its click/drag/close/quit listener stand up here, with the money row over the shared TextInput seam
        // and the trade economy port, bridged from the provider captured at economy-wiring time (trade registers after
        // economy), or left empty when economy is disabled, in which case a trade moves items only. closeAll() drains
        // every live trade on module stop or reload, returning both sides' offered items or keeping them for a player
        // who is gone, so a disable leaves nothing behind.
        var provider = links.economyProvider;
        var currency = links.economyCurrency;
        @org.jspecify.annotations.Nullable TradeEconomy economy = provider != null && currency != null
                ? new ProviderTradeEconomy(provider, currency, ctx.kernel().log(), receipts(ctx))
                : null;
        TradeWiring.Wired wired = TradeWiring.wire(
                ctx,
                links.auditChannel,
                textInput,
                economy,
                persistence,
                bus,
                menus,
                menuBindings,
                plugin.getDataFolder().toPath(),
                links.livePeers,
                plugin::isEnabled,
                links.requestIgnores,
                links.hiddenPlayers);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.onClose(wired::closeAll);
        // The live registry is the whole store a same-server trade has, so the published query reads it directly.
        links.queries.register(UxmTradeQuery.class, new TradeQueries(wired.sessions()));
        // Captured for the relational trade placeholders, which are wired unconditionally after the modules.
        links.tradeSessions = wired.sessions();
        // The hub tile picks the partner, then sends the request /trade <player> sends, under the same node. A typed
        // name that is not on this server goes out as a cross-server request, as it does from the command.
        guiRegistry.register(new ManagementGuiEntry(
                "trade",
                com.uxplima.uxmessentials.trade.domain.TradeMessageKey.TRADE_HUB_TILE,
                Material.BUNDLE,
                com.uxplima.uxmessentials.trade.adapter.inbound.command.TradeCommand.PERMISSION,
                PickPlayerTile.opener(
                        Objects.requireNonNull(links.playerPicker, "playerPicker"),
                        com.uxplima.uxmessentials.trade.domain.TradeMessageKey.TRADE_PICK_TITLE,
                        ctx.kernel().playerLookup(),
                        (player, viewer, target) -> wired.request().accept(player, target.name()))));
        // Both sides of a finished trade count one on the trades board.
        links.boards.define(com.uxplima.uxmlib.board.Board.counter("trades"));
        subscribeUntilClose(ctx, resources, event -> {
            if (event instanceof com.uxplima.uxmessentials.trade.domain.event.TradeCompleted done) {
                links.boards.add(done.initiator().uuid(), "trades", 1);
                links.boards.add(done.partner().uuid(), "trades", 1);
            }
        });
    }

    private static void wireRanks(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // ranks stands up the DB-backed rank pointer, the parsed ladder and the CurrentRank read over the shared
        // persistence DSL (through the ranks persistence factory, so no jOOQ type reaches this layer), then the
        // /rankup and /ranks setrank verbs over the Rankup/SetRank use cases. The rank cost charges through the
        // economy provider captured at economy-wiring time (ranks registers after economy), bridged here into the
        // narrow RankEconomy seam, or left empty when economy is disabled, in which case a priced rank is free. The
        // config-gated /ranks ladder panel registers its spec and bindings into the shared menu engine when on.
        var provider = links.economyProvider;
        var currency = links.economyCurrency;
        // A refund the economy refuses is queued as owed on the economy's pending queue, paid on the next join.
        Optional<ProviderRankEconomy> bridge = provider != null && currency != null
                ? Optional.of(new ProviderRankEconomy(
                        provider,
                        currency,
                        receipts(ctx),
                        com.uxplima.uxmessentials.persistence.economy.WalletRepositories.pendingTransactionRepository(
                                persistence)))
                : Optional.empty();
        Optional<RankEconomy> economy = bridge.map(RankEconomy.class::cast);
        Optional<OwedCredits> owed = bridge.map(OwedCredits.class::cast);
        RanksWiring.Wired wired = RanksWiring.wire(
                plugin,
                ctx,
                persistence,
                economy,
                owed,
                bus,
                guiRegistry,
                menus,
                menuBindings,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        wired.commands().forEach(resources::addCommand);
        // Registered before the online players are loaded, so a quit in between cannot leave a stale entry behind.
        resources.addListener(wired.cacheListener());
        wired.cacheListener().loadOnline(plugin.getServer().getOnlinePlayers());
        // The prestige board ranks the stored prestige levels, read whole at each refresh; a prestige moves the
        // player's own score at once rather than at the next read.
        var prestigeLevels = com.uxplima.uxmessentials.persistence.ranks.PlayerRankRepositories.jooq(persistence);
        links.boards.held(
                "prestige",
                () -> {
                    Map<java.util.UUID, Long> levels = new java.util.HashMap<>();
                    prestigeLevels.prestiged().forEach((player, level) -> levels.put(player, level.longValue()));
                    return levels;
                },
                false,
                Long::toString);
        subscribeUntilClose(ctx, resources, event -> {
            if (event instanceof com.uxplima.uxmessentials.ranks.domain.event.PlayerPrestiged prestiged) {
                links.boards.moved(prestiged.who().uuid(), "prestige", prestiged.level());
            }
        });
        // The autorank scan's repeating task is cancelled on module stop so a disable strands no scheduled work.
        resources.onClose(wired.stop());
        // The rank / next-rank / prestige placeholders read the cached pointer of online players through the
        // CurrentRank use case and the parsed ladder, so a scoreboard refresh never reaches the database.
        links.placeholders.ranks(new StoreRanksPlaceholders(wired.currentRank(), wired.ladder()));
        links.queries.register(
                UxmRanksQuery.class,
                new RanksQueries(
                        wired.currentRank(),
                        wired.ladder(),
                        wired.requirements(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                UxmRanksActions.class,
                source -> new RanksActions(
                        wired.apiWrites(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
    }

    private static void wireSurvival(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus) {
        // survival persists nothing: the per-player mechanic toggles are transient PDC stamps and the config is
        // read once into an immutable snapshot. Each mechanic wires only when its config gate is on, so a disabled
        // tree-feller or veinminer contributes no command and no listener. Its one cross-context collaborator is the
        // economy provider auto-sell credits through: survival registers after economy, so the provider captured at
        // economy-wiring time is bridged here into the narrow SurvivalSales seam, or left empty when economy is
        // disabled, in which case auto-sell is inert. There is no runtime state to drain on stop.
        var provider = links.economyProvider;
        var currency = links.economyCurrency;
        Optional<SurvivalSales> sales = provider != null && currency != null
                ? Optional.of(new ProviderSurvivalSales(provider, currency))
                : Optional.empty();
        SurvivalWiring.Wired wired =
                SurvivalWiring.wire(ctx, sales, guiLayouts, guiRegistry, menus, plugin.getServer());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The per-player mechanic switches are what a HUD wants to show ("auto-pickup: on"), so the same toggle
        // store the listeners read is handed to the expansion; with survival off the seam stays absent.
        links.placeholders.survival(wired.placeholders());
    }

    private static void wirePoses(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            ClaimProvidersConfig claimProviders) {
        // Sit on blocks (/sit) and, when features.player-sit is on, sit on players (right-click, /poses toggle to
        // opt out). The seat is a real, tagged, non-persistent marker armour stand for block-sits; a player-sit has
        // no seat entity: the rider mounts straight onto the carrier and addPassenger chains for stacking.
        // sweepOrphans() runs on enable to reap any seat a prior crash left behind (ghost-prevention), and stop()
        // drains every live seat and clears the registry so a disable or reload leaves zero residual state and no
        // ghost entity. PoseSessions is the single source of truth for who is posing; it plus the PDC-backed
        // player-sit opt-out feed the poses_sitting / poses_toggle placeholder seams. The region gate now respects
        // land claims (the shared ClaimService) and WorldGuard's sit/playersit/pose/crawl flags, governed by the
        // respect-claims / respect-worldguard config toggles; the WorldGuard flags themselves are registered at load
        // (UxmEssentialsPlugin.onLoad), before WorldGuard locks its registry. A bare /poses opens a personal
        // settings/status panel (also on the /uxmess gui hub), and every pose start passes an optional shared
        // uxmessentials.poses.cooldown.<seconds> gate before it begins.
        PosesWiring.Wired wired = PosesWiring.wire(plugin, ctx, guiLayouts, guiRegistry, menus, claimProviders);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.seats().sweepOrphans();
        resources.onClose(wired::stop);
        links.placeholders.poses(new StorePosesPlaceholders(wired.sessions(), wired.playerSitPreferences()));
    }

    private static void wireCustomMenus(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // custommenus consumes the always-on menu engine (the façade + bindings built in PluginModule): it loads the
        // operator's menus/*.conf into the engine on enable and registers the /menu command. There is no per-context
        // repository or listener (the single menu click listener is installed once in bootstrap) so the wiring is a
        // loader run plus the command. The console-dispatch flag is read once in PluginModule and threaded into the
        // engine's action vocabulary there, not here. The /menu editor picker (and the /uxmess gui hub entry) opens
        // through the shared GUI framework, so the layouts, the text-input seam and the hub registry are threaded in.
        CustomMenusWiring.Wired wired = CustomMenusWiring.wire(
                plugin,
                menus,
                menuBindings,
                plugin.getDataFolder().toPath(),
                ctx.kernel().log(),
                ctx.kernel().scheduler(),
                ctx.kernel().messages(),
                new GuiText(ctx.kernel().messages()),
                engineTheme(resources),
                guiLayouts,
                textInput,
                guiRegistry,
                Objects.requireNonNull(resources.menuForms(), "menuForms"));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // /uxmess reload runs what /menu reload runs. Without it the module had no live hook, so the reload told an
        // operator who had just written a menu to restart, and the menu stayed unknown until a second command.
        resources.addReloadTask(wired.reloadTask(ctx.moduleId()));
        // The doctor's windows line reads this: how many of the operator's own menus the engine accepted. It is
        // published rather than counted there because the health checks are built before module wiring runs and
        // because a /menu reload changes the answer.
        resources.menuNames(wired.menuNames());
    }

    private static void wireCustomCommands(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, Menus menus, TextInput textInput) {
        // customcommands consumes the always-on menu engine the same way custommenus does: it reads the operator's
        // commands/custom/*.conf into the domain and registers one Brigadier command per definition. Registering
        // here, inside module wiring, is what puts the registrations in front of applyCatalog, so a custom command
        // lands in commands.conf beside the built-in ones and inherits its rename, alias and per-locale alias
        // handling. The multi-currency facade built above prices a definition that declares a cost.
        Currencies currencies = resources.currencies();
        if (currencies == null) {
            ctx.kernel().log().warn("custom commands wired before the currency facade; priced commands will run free");
            return;
        }
        CustomCommandsWiring.Wired wired = CustomCommandsWiring.wire(
                ctx, menus, currencies, plugin.getDataFolder().toPath(), textInput::prompt);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
    }

    private static void wireTeleport(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings,
            ClaimProvidersConfig claimProviders) {
        // The /rtp cost bridges to the resolved economy provider lazily: teleport is wired before economy, so the
        // provider/currency are read through suppliers at charge time (free until economy is up, free for good when
        // economy is disabled), mirroring the worlds entry fee. The affordability is checked before the search; the
        // debit and any refund run off-tick when the warmup ends.
        LinkedTeleportFee fee = new LinkedTeleportFee(
                () -> links.economyProvider,
                () -> links.economyCurrency,
                ctx.kernel().scheduler(),
                ctx.kernel().log(),
                receipts(ctx));
        // Guard regions are looked up when RTP asks, since guard may wire after teleport or be switched off.
        com.uxplima.uxmessentials.teleport.application.port.ProtectedLand guardRegions = where -> links.queries
                .find(com.uxplima.uxmessentials.api.query.UxmGuardQuery.class)
                .map(guard -> !guard.within(
                                new com.uxplima.uxmessentials.api.view.UxmLocation(
                                        where.world().name(), where.x(), where.y(), where.z()),
                                0)
                        .isEmpty())
                .orElse(false);
        TeleportWiring.Wired wired = TeleportWiring.wire(
                plugin,
                ctx,
                persistence,
                bus,
                links.network,
                guiLayouts,
                guiRegistry,
                menus,
                menuBindings,
                fee,
                claimProviders,
                guardRegions,
                links.hops,
                links.presence,
                links.requestIgnores,
                links.hiddenPlayers);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.worldPhase().run("rtp pool warmup", wired::warmRtpPool);
        resources.onClose(wired::stop);
        links.teleportEngine = wired.services().engine();
        // The teleport PAPI seam reads the same cooldown gate, warmup tracker, /back store, tpa registry and
        // /tptoggle flags the teleport commands do, so a placeholder matches what the player experiences.
        links.placeholders.teleport(new ServicesTeleportPlaceholders(
                ctx.kernel().cooldowns(),
                wired.services().warmupTracker(),
                wired.services().backStore(),
                wired.services().requests(),
                wired.services().flags(),
                java.time.Clock.systemUTC()));
        links.queries.register(
                UxmTeleportQuery.class,
                new TeleportQueries(
                        wired.services().requests(),
                        wired.services().backStore(),
                        ctx.kernel().playerLookup()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmTeleportActions.class,
                source -> new com.uxplima.uxmessentials.teleport.adapter.outbound.api.TeleportActions(
                        wired.services().executor(),
                        wired.services().captureBack(),
                        wired.services().settings(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().permissions(),
                        ctx.kernel().scheduler()));
        // Captured for staff (wired last), which binds its COMPASS gadget and /stafflist to this admin engine.
        links.staffTeleport = new com.uxplima.uxmessentials.staff.adapter.StaffWiring.TeleportSeam(
                wired.services().engine(), wired.services().crossServerStaff());
        // Captured for moderation, which lands later and rebinds this jail gate to the real jail policy.
        links.jailGate = wired.jailGate();
        // Captured for vanish, which lands later and rebinds this seam so a cross-server request to a vanished
        // player reads as offline to a requester who may not see them.
        links.requestVisibility = wired.requestVisibility();
        // Captured for homes, which lands later and rebinds this seam so the respawn chain's HOME step resolves.
        links.homeRespawnLocator = wired.homeRespawnLocator();
        links.warpRespawnLocator = wired.warpRespawnLocator();
        // Captured for the worlds void rescue, whose "spawn" step must land exactly where /spawn would.
        links.spawnResolver = wired.services().resolveSpawn()::resolveDefault;
    }

    private static void wireWorlds(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // worlds builds its cached jOOQ WorldRepository over persistence.dsl() and its BukkitWorldEngine over the
        // plugin's Server. It delegates /worlds tp and /worlds spawn execution to the captured teleport engine (wired
        // earlier) and charges the per-world entry fee through the economy bridge, but economy lands after worlds, so
        // the fee resolves its provider/currency lazily at charge time (free until economy is up, free for good when
        // economy is disabled). Once the worlds are up, this backend claims the unclaimed world rows it has, then the
        // reconcile (adopt already-loaded worlds, auto-load registered ones) runs over this backend's rows only, and
        // the import-folder candidates are refreshed off-tick. The in-process bus is the concrete publisher so the
        // live-apply subscriber (re-apply stored settings on world load / setting change) can be registered here and
        // unsubscribed on stop; the kernel port exposes only publish.
        TeleportEngine engine = Objects.requireNonNull(
                links.teleportEngine,
                "worlds /worlds tp and /worlds spawn delegate teleport execution but the teleport engine is unavailable");
        WorldEntryFee entryFee = new LinkedWorldEntryFee(() -> links.economyProvider, () -> links.economyCurrency);
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
        // The void rescue resolves its "spawn" step through the same /spawn resolution the teleport context uses
        // and its "warp:" step through the warps snapshot, both captured as seams so worlds keeps its single
        // documented teleport dependency and a disabled warps module simply resolves no warp step.
        var spawnResolver = Objects.requireNonNull(
                links.spawnResolver,
                "the worlds void rescue resolves spawns through the teleport context but it is unavailable");
        MutableWarpRespawnLocator warpLocator = links.warpRespawnLocator;
        RescueTargets rescueTargets = new TeleportRescueTargets(
                spawnResolver, name -> warpLocator == null ? Optional.empty() : warpLocator.respawnWarp(name));
        WorldsWiring.Wired wired = WorldsWiring.wire(
                ctx,
                persistence,
                bus,
                plugin.getServer(),
                events,
                engine,
                entryFee,
                guiLayouts,
                textInput,
                menus,
                menuBindings,
                rescueTargets,
                links.hops,
                // Off a network, or under the shipped default name, a backend records no server on its worlds.
                links.network.enabled(),
                links.presence,
                plugin.getDataFolder().toPath());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // Capture the generator resolver for the plugin's getDefaultWorldGenerator hook before kicking the
        // reconcile: auto-load may load a world declaring generator: uxmEssentials:void|flat, which routes
        // back through that hook, so the resolver must be reachable first.
        resources.worldGeneratorResolver(wired.generatorResolver());
        resources.onClose(links.importTargets.worlds(wired.repository()));
        links.placeholders.worlds(wired.worldsPlaceholders());
        links.queries.register(
                UxmWorldsQuery.class,
                new WorldQueries(
                        wired.repository(),
                        wired.engine(),
                        wired.accessPolicy(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmWorldsActions.class,
                source -> new com.uxplima.uxmessentials.worlds.adapter.outbound.api.WorldActions(
                        wired.apiWrites(), ctx.kernel().scheduler(), source));
        // The claim and reconcile read the loaded worlds, which exist only once the server has made them.
        resources.worldPhase().run("worlds claim and reconcile", wired.startReconcile());
        resources.onClose(wired.stop());
        // Open the same /world gui world picker from the management hub, gated by the existing world-gui node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "worlds",
                com.uxplima.uxmessentials.worlds.domain.WorldEditorMessageKey.LIST_TITLE,
                Material.GRASS_BLOCK,
                DestinationPermissions.WORLD_GUI,
                (player, viewer) -> wired.openWorldList().accept(player, viewer)));
    }

    private static void wireHomes(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            ClaimProvidersConfig claimProviders) {
        TeleportEngine engine = Objects.requireNonNull(
                links.teleportEngine, "homes delegates teleport execution but the teleport engine is unavailable");
        PaidTeleports paid = paidTeleports(ctx, resources);
        HomesWiring.Wired wired = HomesWiring.wire(
                plugin,
                ctx,
                persistence,
                engine,
                paid,
                Optional.ofNullable(links.homeEconomy),
                bus,
                links.hops,
                // Off a network, or under the shipped default name, a backend records no server on its homes.
                links.network.recordedServer().isPresent(),
                links.presence,
                guiLayouts,
                resources,
                textInput,
                menus,
                menuBindings,
                claimProviders);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.worldPhase().run("home server claim", wired.serverAdoption());
        // Rebind the teleport context's home-respawn seam (built while it still resolved to empty) to the
        // cache-backed locator, so a HOME step in a configured respawn chain now lands on the player's home.
        // When teleport is disabled its holder is absent and this bind is a no-op.
        bindHomeRespawn(links, new RepositoryHomeRespawnLocator(wired.repository(), wired.elsewhere()));
        resources.onClose(links.importTargets.homes(wired.cache()));
        links.placeholders.homes(new RepositoryHomesPlaceholders(wired.repository(), wired.quota()));
        links.queries.register(
                UxmHomesQuery.class,
                new HomeQueries(
                        wired.repository(),
                        wired.quota(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                UxmHomeActions.class,
                source -> new com.uxplima.uxmessentials.homes.adapter.outbound.api.HomeActions(
                        wired.apiWrites(),
                        wired.repository(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().scheduler()));
        // Open the same /home slot-grid menu from the management hub, gated by the existing home-use node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "homes",
                com.uxplima.uxmessentials.homes.domain.HomesMessageKey.HOME_MENU_TITLE,
                Material.RED_BED,
                DestinationPermissions.HOME_USE,
                (player, viewer) -> wired.listView().open(player)));
    }

    /**
     * The settlement of a module's paid local teleports, closed with the module so a charge still waiting on its
     * teleport when the module stops is logged for an operator rather than lost without a trace.
     */
    private static PaidTeleports paidTeleports(ModuleContext ctx, CloseableResources resources) {
        PaidTeleports paid =
                new PaidTeleports(ctx.kernel().scheduler(), ctx.kernel().log());
        resources.onClose(paid::close);
        return paid;
    }

    private static void bindHomeRespawn(ContextLinks links, HomeRespawnLocator locator) {
        MutableHomeRespawnLocator holder = links.homeRespawnLocator;
        if (holder != null) {
            holder.bind(locator);
        }
    }

    private static void wireEconomy(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            Integrations hooks,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            AtomicReference<EconomyBackends> menuCurrencyBackends) {
        EconomyWiring.Wired wired = EconomyWiring.wire(
                plugin,
                ctx,
                links.auditChannel,
                persistence,
                bus,
                hooks,
                textInput,
                links.playerPicker,
                menus,
                menuBindings,
                plugin.getDataFolder().toPath(),
                links.dailyRewards,
                Objects.requireNonNull(links.playerNotices, "playerNotices"));
        // Fill the deferred reference the menu-currency façade was handed at menu-wiring time (above): from here on
        // a give-money click resolves against the same backend and currency registries a warp fee spends through.
        menuCurrencyBackends.set(new EconomyBackends(wired.backends(), wired.currencies()));
        resources.onClose(links.importTargets.wallets(wired.cache()));
        links.economyProvider = wired.provider();
        links.economyCurrency = wired.defaultCurrency();
        wireMoneyBoards(ctx, resources, links, wired.defaultCurrency());
        links.economyCurrencies = wired.currencies();
        links.economyBackends = wired.backends();
        links.economyAllowsNonAtomicRecurring = wired.allowNonAtomicRecurring();
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.start();
        resources.onClose(wired::stop);
        // Open the same /wallet dashboard from the management hub, gated by the existing wallet node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "economy",
                com.uxplima.uxmessentials.economy.domain.EconomyMessageKey.WALLET_GUI_TITLE,
                Material.GOLD_INGOT,
                EconomyPermissions.ECONOMY_WALLET,
                (player, viewer) -> wired.walletView().open(player, wired.defaultCurrency())));
        // Captured for warps, kits, homes, and vaults, which land after economy and charge a recorded cost
        // through it.
        links.warpEconomy = wired.warpEconomy();
        links.kitEconomy = wired.kitEconomy();
        links.homeEconomy = wired.homeEconomy();
        links.vaultEconomy = wired.vaultEconomy();
        links.npcEconomy = wired.npcEconomy();
        links.placeholders.economy(new ProviderEconomyPlaceholders(
                wired.provider(), wired.defaultCurrency(), wired.amountFormat(), BalTop.MAX_PAGE_SIZE));
        links.queries.register(
                UxmEconomyQuery.class,
                new EconomyQueries(
                        wired.provider(),
                        wired.currencies(),
                        wired.snapshots(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                UxmEconomyActions.class,
                source -> new com.uxplima.uxmessentials.economy.adapter.outbound.api.EconomyActions(
                        wired.admin(),
                        wired.provider(),
                        wired.currencies(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        source));
        // Publish a balance leaderboard source for the holograms module (wired later): the lock-free baltop
        // snapshot, mapped into ranked name/score rows. The composition root is the only place that may bridge
        // the two contexts, so the provider is a lambda here rather than a class in either context.
        BaltopSnapshots baltop = wired.snapshots();
        Currency currency = wired.defaultCurrency();
        links.balanceLeaderboard = limit -> baltop.top(currency, limit).stream()
                .map(row -> new LeaderboardEntry(row.owner().name(), MoneyFormat.withSymbol(row.balance())))
                .toList();
    }

    private static void bindWarpRespawn(ContextLinks links, RepositoryWarpRespawnLocator locator) {
        MutableWarpRespawnLocator holder = links.warpRespawnLocator;
        if (holder != null) {
            holder.bind(locator);
        }
    }

    private static void wireWarps(
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        TeleportEngine engine = Objects.requireNonNull(
                links.teleportEngine, "warps delegates teleport execution but the teleport engine is unavailable");
        PaidTeleports paid = paidTeleports(ctx, resources);
        WarpsWiring.Wired wired = WarpsWiring.wire(
                ctx,
                persistence,
                engine,
                paid,
                Optional.ofNullable(links.warpEconomy),
                bus,
                links.hops,
                links.network.recordedServer(),
                links.presence,
                guiLayouts,
                textInput,
                menus,
                menuBindings);
        links.warpEditorView = wired.editorView();
        links.warpPlayerWarpHandle = wired.playerWarpHandle();
        links.warpPlayerWarpGoTo = wired.playerWarpGoTo();
        links.warpTeleportRegistry = wired.teleportRegistry();
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.onClose(wired::stop);
        resources.worldPhase().run("warp server claim", wired.serverAdoption());
        bindWarpRespawn(links, new RepositoryWarpRespawnLocator(wired.repository()));
        resources.onClose(links.importTargets.warps(wired.cache()));
        links.placeholders.warps(new RepositoryWarpsPlaceholders(wired.listWarps()));
        links.queries.register(
                UxmWarpsQuery.class,
                new WarpQueries(
                        wired.repository(),
                        wired.listWarps(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                UxmWarpActions.class,
                source -> new com.uxplima.uxmessentials.warps.adapter.outbound.api.WarpActions(
                        wired.setWarp(),
                        wired.moveWarp(),
                        wired.delWarp(),
                        wired.repository(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().scheduler(),
                        source));
        // Open the same /warp list browse menu from the management hub, resolving the viewer's visible warps
        // through the identical ListWarps filter the command uses, gated by the existing warp-use node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "warps",
                com.uxplima.uxmessentials.warps.domain.WarpsMessageKey.WARP_MENU_TITLE,
                Material.ENDER_PEARL,
                DestinationPermissions.WARP_USE,
                (player, viewer) ->
                        wired.warpMenu().open(player, viewer, wired.listWarps().available(viewer))));
    }

    private static void wireKits(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // Definitions live in modules/kits/kits/<id>.conf. One-time claims are transient PDC on a single server and
        // the shared database on a network, so a kit claimed on one backend stays claimed on the others.
        // The per-kit cost charges through the economy bridge captured during economy wiring when present. The admin
        // /kit editor manager renders through the always-on menu engine, so the engine façade + bindings are handed in.
        KitsWiring.Wired wired = KitsWiring.wire(
                plugin,
                ctx,
                Optional.ofNullable(links.kitEconomy),
                links.networkClaims,
                Objects.requireNonNull(links.claimLedger, "claimLedger"),
                Objects.requireNonNull(links.firstJoins, "firstJoins"),
                Objects.requireNonNull(links.kitResets, "kitResets"),
                guiLayouts,
                textInput,
                menus,
                menuBindings,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.onClose(wired::stop);
        resources.onClose(links.importTargets.kits(wired.repository()));
        wired.localClaims().ifPresent(local -> resources.onClose(links.importTargets.kitClaims(local)));
        links.placeholders.kits(new KitAccessPlaceholders(wired.repository(), wired.access(), wired.listKits()));
        links.queries.register(
                UxmKitsQuery.class,
                new KitQueries(
                        wired.repository(),
                        wired.access(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                UxmKitActions.class,
                source -> new com.uxplima.uxmessentials.kits.adapter.outbound.api.KitActions(
                        wired.repository(),
                        wired.granter(),
                        wired.claimKit(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // Open the same /kit browse menu from the management hub, resolving the viewer's available kits through
        // the identical ListKits filter the command uses, gated by the existing kit-use node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "kits",
                com.uxplima.uxmessentials.kits.domain.KitsMessageKey.KIT_MENU_TITLE,
                Material.CHEST,
                ContentPermissions.KIT_USE,
                (player, viewer) ->
                        wired.kitMenu().open(player, viewer, wired.listKits().available(viewer))));
    }

    private static void wirePlayerstate(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // playerstate's only durable state is the per-day playtime ledger behind /playtime, built over
        // persistence.dsl(); the per-player snapshot map stays transient in-memory and all live-player
        // reconciliation routes through the kernel Scheduler port onto the owning region thread. The AFK-aware
        // playtime sampler is armed below and stopped on module disable, leaving no orphaned tick.
        // Every active second the sampler credits is also counted on the playtime board; its all-time board reads the
        // ledger itself, corrections included, so it ranks the whole history and not only what was counted since.
        PlaytimeRepository playtimeRepository =
                new com.uxplima.uxmessentials.playerstate.adapter.outbound.BoardCountingPlaytime(
                        PlaytimeRepositories.jooq(persistence),
                        (player, seconds) -> links.boards.add(player, "playtime", seconds));
        links.boards.held(
                "playtime",
                playtimeRepository::activeTotals,
                true,
                seconds -> com.uxplima.uxmessentials.playerstate.application.PlaytimeFormat.compact(
                        java.time.Duration.ofSeconds(seconds)));
        MirrorWindow mirrorWindow = new MirrorWindow(
                ctx.kernel().messages(),
                menus,
                plugin.getDataFolder().toPath(),
                ctx.kernel().log());
        mirrorWindow.register(menuBindings);
        PlayerstateWiring.Wired wired = PlayerstateWiring.wire(
                plugin,
                ctx,
                playtimeRepository,
                guiLayouts,
                menus,
                mirrorWindow,
                links.teams,
                (player, behaviour) -> links.queries
                        .find(com.uxplima.uxmessentials.api.query.UxmGuardQuery.class)
                        .flatMap(guard -> guard.behaviour(player.getUniqueId(), behaviour))
                        .filter("deny"::equals)
                        .isPresent(),
                links.presence,
                PlayerArgument::mayLocate);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        links.placeholders.playerstate(new StorePlayerstatePlaceholders(wired.store(), wired.info()));
        links.queries.register(
                UxmPlaytimeQuery.class,
                new PlaytimeQueries(playtimeRepository, ctx.kernel().scheduler(), java.time.Clock.systemUTC()));
        links.queries.register(
                UxmPlayerStateQuery.class,
                new PlayerStateQueries(wired.store(), ctx.kernel().playerLookup()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmPlayerStateActions.class,
                source -> new com.uxplima.uxmessentials.playerstate.adapter.outbound.api.PlayerStateActions(
                        com.uxplima.uxmessentials.playerstate.adapter.outbound.api.PlayerStateApiWrites.of(
                                wired.services()),
                        wired.store(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        source));
        // Captured for staff (wired last), which binds its EXAMINE gadget to this /invsee open use case.
        links.staffOpenContainer = wired.services().openContainer();
        // The item commands that copy or clear a container reach offline players through the same storage, which
        // counts only while this module tracks who is joining.
        links.offlineStorage = wired.offlineStorage();
        resources.onClose(() -> links.offlineStorage =
                com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage.unavailable());
        // Captured so presence (wired later) rebinds the playtime sampler's AFK seam to its live store, so the
        // sampler splits active vs AFK seconds. Until then, or when presence is disabled, it counts all active.
        links.playtimeAfkStatus = wired.afkStatus();
        registerPlayerstateTiles(ctx, links, guiRegistry, wired);
    }

    /**
     * The playerstate hub tiles: the viewer's own playtime panel, and the inventory and ender chest windows, which ask
     * for the player first. Each tile sits under its command's use node, and a pick of somebody else also takes the
     * command's others node, so the hub opens nothing the command would refuse.
     */
    private static void registerPlayerstateTiles(
            ModuleContext ctx, ContextLinks links, ManagementGuiRegistry guiRegistry, PlayerstateWiring.Wired wired) {
        KernelPorts kernel = ctx.kernel();
        com.uxplima.uxmessentials.playerstate.application.OpenContainer open =
                wired.services().openContainer();
        com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView picker =
                Objects.requireNonNull(links.playerPicker, "playerPicker");
        OthersGate invsee = new OthersGate(kernel.permissions(), PlayerstatePermissions.INVSEE_OTHERS);
        OthersGate endersee = new OthersGate(kernel.permissions(), PlayerstatePermissions.ENDERSEE_OTHERS);
        guiRegistry.register(new ManagementGuiEntry(
                "playerstate-invsee",
                PlayerstateMessageKey.INVSEE_HUB_TILE,
                Material.SPYGLASS,
                PlayerstatePermissions.INVSEE_USE,
                PickPlayerTile.opener(
                        picker,
                        PlayerstateMessageKey.INVSEE_PICK_TITLE,
                        kernel.playerLookup(),
                        (player, viewer, target) -> {
                            if (invsee.allows(viewer, target)) {
                                open.openInventory(viewer, target);
                            } else {
                                refuse(kernel, viewer);
                            }
                        })));
        guiRegistry.register(new ManagementGuiEntry(
                "playerstate-endersee",
                PlayerstateMessageKey.ENDERSEE_HUB_TILE,
                Material.ENDER_EYE,
                PlayerstatePermissions.ENDERSEE_USE,
                PickPlayerTile.opener(
                        picker,
                        PlayerstateMessageKey.ENDERSEE_PICK_TITLE,
                        kernel.playerLookup(),
                        (player, viewer, target) -> {
                            if (endersee.allows(viewer, target)) {
                                open.openEnderChest(viewer, target);
                            } else {
                                refuse(kernel, viewer);
                            }
                        })));
        guiRegistry.register(new ManagementGuiEntry(
                "playerstate-playtime",
                PlayerstateMessageKey.PLAYTIME_GUI_TITLE,
                Material.DAYLIGHT_DETECTOR,
                PlayerstatePermissions.PLAYTIME_USE,
                (player, viewer) -> wired.playtimeView().open(player, viewer, viewer)));
    }

    /** The no-permission line a refused hub pick answers, as the command answers a refused name. */
    private static void refuse(KernelPorts kernel, PlayerRef viewer) {
        kernel.messageSink()
                .deliver(viewer, kernel.messages().resolve(viewer, SharedMessageKey.COMMAND_NO_PERMISSION, Map.of()));
    }

    private static void wireMessaging(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // messaging builds its jOOQ mail/ignore stores over persistence.dsl() and its reply / socialspy / toggle
        // stores over the settings every backend shares. The mute gate starts on MutePolicy.NEVER and is captured
        // here so moderation rebinds it when it lands; the vanish gate degrades to "fully visible" without
        // presence.
        // The management GUIs consume the SP0 framework: a GuiText over the shared catalog, the data-folder layout
        // loader, and the shared text-input seam (installed once in wireModules) for the ignore-list add prompt.
        // /msgsettings opens the settings panel; /ignore and /mail with no args open the ignore-list and mailbox.
        GuiText guiText = new GuiText(ctx.kernel().messages());
        // The vanish gate reads the one vanish authority captured during vanish wiring (which lands before messaging),
        // or degrades to ALWAYS_VISIBLE ("no one is hidden") when the vanish module is disabled.
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanishStore = links.vanishStore;
        com.uxplima.uxmessentials.messaging.application.port.VanishVisibility vanish = vanishStore == null
                ? com.uxplima.uxmessentials.messaging.application.port.VanishVisibility.ALWAYS_VISIBLE
                : new com.uxplima.uxmessentials.messaging.adapter.outbound.AuthorityVanishVisibility(
                        vanishStore,
                        java.util.Objects.requireNonNull(links.vanishNetwork),
                        java.util.Objects.requireNonNull(links.vanishLevelResolver),
                        ctx.kernel().playerLookup()::isOnline);
        MessagingWiring.Wired wired = MessagingWiring.wire(
                plugin,
                ctx,
                persistence,
                Optional.empty(),
                vanish,
                bus,
                links.presence,
                guiText,
                guiLayouts,
                textInput,
                menus,
                menuBindings);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        links.mutePolicy = wired.mutePolicy();
        links.afkStatus = wired.afkStatus();
        // /ignore for everything refuses the ignored player's teleport and trade requests too.
        com.uxplima.uxmessentials.messaging.application.port.IgnoreStore ignoreLists =
                wired.stores().ignores();
        links.requestIgnores.bind((owner, other) -> ignoreLists
                .load(owner)
                .blocks(other, com.uxplima.uxmessentials.messaging.domain.IgnoreChannel.REQUEST));
        // A menu's whisper action is a private message from the clicking player, routed as /msg routes one. The text
        // is the operator's, so it keeps its styling.
        MessagingActions.bindWhispers((from, target, text) -> wired.privateMessages()
                .send(
                        com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(from),
                        target,
                        com.uxplima.uxmessentials.messaging.domain.MessageBody.of(text.replace('§', ' '))));
        resources.onClose(MessagingActions::unbindWhispers);
        // The messaging PAPI seam reads the same mail/conversation/toggle/socialspy/ignore stores the messaging
        // commands hold, so a placeholder matches the player's in-game mail count and toggle state.
        links.placeholders.messaging(wired.placeholders());
        links.queries.register(
                UxmMessagingQuery.class,
                new MessagingQueries(
                        wired.stores().mail(),
                        wired.stores().ignores(),
                        wired.stores().toggles(),
                        wired.stores().socialSpy(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmMessagingActions.class,
                source -> new com.uxplima.uxmessentials.messaging.adapter.outbound.api.MessagingActions(
                        wired.apiWrites(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        source));
        // Register two /uxmess gui hub entries, the settings panel and the mailbox, gated by the messaging GUI
        // node. The ignore-list opens from /ignore with no args; it is not a hub entry of its own.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "messaging-settings",
                com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey.GUI_SETTINGS_TITLE,
                Material.WRITABLE_BOOK,
                SocialPermissions.MESSAGING_GUI,
                (player, viewer) -> wired.guiViews().openSettings(player, viewer)));
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "messaging-mailbox",
                com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey.GUI_MAIL_TITLE,
                Material.PAPER,
                SocialPermissions.MESSAGING_GUI,
                (player, viewer) -> wired.guiViews().openMailbox(player, viewer)));
        // Captured for staff (wired last), which binds its staff chat to the messaging staff-audience resolver.
        links.staffAudience = new com.uxplima.uxmessentials.messaging.adapter.outbound.BukkitStaffAudience();
    }

    /**
     * What keeps {@code /seen} from showing a vanished player as online to someone who may not see them: the vanish
     * authority here and the vanish rows every backend shares, or nothing to hide with the vanish module disabled.
     */
    private static com.uxplima.uxmessentials.moderation.application.port.SeenVisibility seenVisibility(
            ContextLinks links, Persistence persistence) {
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanishStore = links.vanishStore;
        com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver levels = links.vanishLevelResolver;
        if (vanishStore == null || levels == null) {
            return com.uxplima.uxmessentials.moderation.application.port.SeenVisibility.ALWAYS_VISIBLE;
        }
        return new com.uxplima.uxmessentials.moderation.adapter.outbound.VanishSeenVisibility(
                vanishStore, com.uxplima.uxmessentials.persistence.vanish.VanishRecordStores.jooq(persistence), levels);
    }

    private static void wireModeration(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            IpCapture ipCapture) {
        // moderation builds its jOOQ ModerationRepository over persistence.dsl(), the audit logger on the
        // dedicated audit channel, and the login/join/freeze listeners. It rebinds the messaging mute gate and
        // the teleport jail gate captured during their wiring to the real policies. When either context is
        // disabled its holder is absent, so the bind is a no-op and that gate stays NEVER. It opts into
        // cross-server live enforcement through the bus handle: a ban on a peer kicks the player here if they
        // are online (the durable ban is already enforced on every backend's login regardless of the bus).
        // The management GUI consumes the SP0 framework (a GuiText over the shared catalog, the data-folder
        // layout loader): /mod with no args and the /uxmess gui hub both open the active-punishments list.
        ModerationWiring.GateSinks gates =
                new ModerationWiring.GateSinks(policy -> bindMute(links, policy), gate -> bindJail(links, gate));
        com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText guiText =
                new com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText(
                        ctx.kernel().messages());
        ModerationWiring.Wired wired = ModerationWiring.wire(
                plugin,
                ctx,
                links.auditChannel,
                persistence,
                gates,
                bus,
                links.hops,
                links.networked,
                guiText,
                guiLayouts,
                textInput,
                Objects.requireNonNull(links.playerPicker, "playerPicker"),
                menus,
                menuBindings,
                plugin.getDataFolder().toPath(),
                ipCapture.store(),
                ipCapture.tokens(),
                ipCapture.relays(),
                links.presence,
                seenVisibility(links, persistence));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The players already online when the module starts (a reload) never join, so their mutes are read here.
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            wired.mutePolicy().joined(com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(online));
        }
        resources.onClose(wired::stop);
        resources.worldPhase().run("jail server claim", wired.jailServerAdoption());
        // A mute or unmute issued here updates the in-memory mute of a connected player as it lands. A ban issued here
        // also removes the other spellings of the banned name it reaches, and a lift or a longer mute reaches the
        // copies its sanction made on other spellings; both read storage, so they run on the async lane.
        subscribeUntilClose(ctx, resources, event -> {
            if (event instanceof com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent moderation) {
                wired.mutePolicy().onEvent(moderation);
            }
            if (event instanceof com.uxplima.uxmessentials.moderation.domain.event.PlayerTempbanned banned) {
                ctx.kernel().scheduler().async(() -> wired.bans().onBanned(banned));
            }
            if (event instanceof com.uxplima.uxmessentials.moderation.domain.event.PlayerUnmuted
                    || event instanceof com.uxplima.uxmessentials.moderation.domain.event.PlayerUnjailed
                    || event instanceof com.uxplima.uxmessentials.moderation.domain.event.PlayerMuted) {
                com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent change =
                        (com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent) event;
                ctx.kernel().scheduler().async(() -> wired.copies().onEvent(change));
            }
        });
        // Connected players' mutes are read again every minute, and after an import that stored sanctions, so a
        // change that reached the database without a bus frame still reaches the in-memory copy.
        AutoCloseable muteRefresh =
                ctx.kernel().scheduler().repeatGlobal(wired.mutePolicy()::refreshAll, MUTE_REFRESH, MUTE_REFRESH);
        resources.onClose(() -> {
            try {
                muteRefresh.close();
            } catch (Exception failure) {
                ctx.kernel().log().error("event=online_mute_refresh_stop_failed", failure);
            }
        });
        resources.onClose(links.importTargets.mutes(wired.mutePolicy()::refreshAll));
        // A reload can rename or add command aliases, so the muted-command list reads its commands' names again.
        resources.addReloadTask(ReloadTask.kernel(
                "muted commands",
                wired.mutedCommands()::forgetCommandNames,
                "names of the blocked commands re-read on next use"));
        links.placeholders.moderation(new GateModerationPlaceholders(
                wired.mutePolicy(),
                wired.jailGate(),
                wired.repository(),
                wired.sanctions(),
                ctx.kernel().messages(),
                wired.clock()));
        links.queries.register(
                UxmModerationQuery.class,
                new ModerationQueries(
                        wired.repository(),
                        wired.sanctionHistory(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        ctx.kernel().messages(),
                        wired.clock()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmModerationActions.class,
                source -> new com.uxplima.uxmessentials.moderation.adapter.outbound.api.ModerationActions(
                        wired.apiWrites(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        ctx.kernel().messages(),
                        source));
        // Register the moderation management GUI on the /uxmess gui hub, gated by the moderation GUI node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "moderation",
                com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey.MOD_GUI_LIST_TITLE,
                org.bukkit.Material.IRON_BARS,
                EnforcementPermissions.MODERATION_GUI,
                (player, viewer) -> wired.guiViews().open(player, viewer)));
        // Captured for staff (wired last), which binds its FREEZE gadget to the audited freeze use case and the
        // live freeze-state read (BukkitSanctions is the Sanctions adapter).
        links.staffModerationFreeze = new com.uxplima.uxmessentials.staff.adapter.StaffWiring.ModerationFreezeSeam(
                wired.freeze(), wired.sanctions());
        // Captured for security (wired later): a verification lockout is issued as an ordinary tempban here rather
        // than the security module keeping a private ban list staff cannot see or lift.
        links.securityLockoutBan = wired.tempBan();
    }

    private static void wireItemworld(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // itemworld persists nothing: it is the full item/world command surface as stateless ACL-thin
        // mutations validated at the adapter boundary and applied through the kernel Scheduler. The only runtime
        // state is the powertool/unlimited per-player toggles and the item-PDC powertool bindings, all transient
        // and dropped with the wiring on module stop. /repair /repairall /hat /more are item commands, so itemworld
        // owns them rather than playerstate, and the two modules never double-register. The utilities
        // hub, the /recipe grid, and the /entitycount tally render through the shared menu engine.
        // /skull draws a head from the skin the skin module stores, read through the link at the moment it asks:
        // skin is wired after itemworld.
        ItemworldWiring.Wired wired = ItemworldWiring.wire(
                plugin,
                ctx,
                links.auditChannel,
                guiLayouts,
                textInput,
                menus,
                menuBindings,
                account -> links.storedSkins.of(account),
                links.presence,
                PlayerArgument::mayLocate,
                () -> links.offlineStorage);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // Write back any still-open in-inventory shulker view before the module stops, so no edit is lost on disable.
        resources.onClose(wired.shulkerView()::flushAll);
        // Register the itemworld utilities hub on the /uxmess gui hub, gated by the itemworld GUI node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "itemworld",
                com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey.GUI_HUB_TITLE,
                Material.CRAFTING_TABLE,
                ItemworldPermissions.ITEMWORLD_GUI,
                (player, viewer) -> wired.hubView().open(player)));
        // The one readable corner of an otherwise stateless module: the command bindings a player stamped onto
        // their own items, read from the same item PDC /powertoollist reads.
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmItemworldQuery.class,
                new com.uxplima.uxmessentials.itemworld.adapter.outbound.api.ItemworldQueries(
                        wired.powertools(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // The same two personal switches and the same item binding, readable from a HUD rather than only from
        // /powertoollist.
        links.placeholders.itemworld(wired.placeholders());
    }

    private static void wireVaults(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            Bus bus,
            ContextLinks links,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // vaults builds its cached jOOQ VaultRepository over persistence.dsl(), the audit logger on the dedicated
        // audit channel, the inventory-holder GUI and the InventoryClose save listener. It opts into cross-server
        // sync through the bus handle: a remote vault save invalidates exactly that vault here. The economy
        // bridge captured during economy wiring is handed in so a configured vault cost can be charged; when it
        // is absent a configured cost is recorded but never charged. The selector is registered with and opened
        // through the shared menu engine. On stop the still-open vault windows are close-and-saved before the pool
        // closes.
        VaultsWiring.Wired wired = VaultsWiring.wire(
                plugin,
                ctx,
                links.auditChannel,
                persistence,
                bus,
                Optional.ofNullable(links.vaultEconomy),
                menus,
                menuBindings);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        links.placeholders.vaults(
                new RepositoryVaultsPlaceholders(wired.repository(), wired.amountQuota(), wired.sizeQuota()));
        links.queries.register(
                UxmVaultsQuery.class,
                new VaultQueries(
                        wired.repository(),
                        wired.amountQuota(),
                        wired.sizeQuota(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmVaultsActions.class,
                source -> new com.uxplima.uxmessentials.vaults.adapter.outbound.api.VaultActions(
                        wired.services().openVault(),
                        wired.services().deleteVault(),
                        wired.services().renameVault(),
                        wired.services().setVaultIcon(),
                        wired.view(),
                        wired.services().allowCustomIcon(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // Open the same /vault selector from the management hub, gated by the existing vault-use node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "vaults",
                com.uxplima.uxmessentials.vaults.domain.VaultsMessageKey.VAULT_SELECTOR_TITLE,
                Material.ENDER_CHEST,
                DestinationPermissions.VAULT_USE,
                (player, viewer) -> wired.selector().open(player)));
    }

    private static void bindMute(
            ContextLinks links, com.uxplima.uxmessentials.messaging.application.port.MutePolicy policy) {
        MutableMutePolicy holder = links.mutePolicy;
        if (holder != null) {
            holder.bind(policy);
        }
    }

    private static void bindJail(
            ContextLinks links, com.uxplima.uxmessentials.teleport.application.port.JailGate gate) {
        MutableJailGate holder = links.jailGate;
        if (holder != null) {
            holder.bind(gate);
        }
    }

    private static void bindAfk(
            ContextLinks links, com.uxplima.uxmessentials.messaging.application.port.AfkStatus status) {
        MutableAfkStatus holder = links.afkStatus;
        if (holder != null) {
            holder.bind(status);
        }
    }

    private static void bindPlaytimeAfk(
            ContextLinks links, com.uxplima.uxmessentials.playerstate.application.port.AfkStatus status) {
        com.uxplima.uxmessentials.playerstate.adapter.outbound.MutablePlaytimeAfkStatus holder =
                links.playtimeAfkStatus;
        if (holder != null) {
            holder.bind(status);
        }
    }

    private static void wireVanish(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus) {
        // vanish is the single vanish authority: an in-memory ConcurrentHashMap of who is vanished, the /vanish
        // command, the Bukkit hide-show view (which drops both the player entity and their tab entry for ineligible
        // viewers), and the login/join/quit listeners. Each player's vanish is written to the player_vanish table so it
        // survives a server switch (and a restart for a persist holder), and the network presence ages out the
        // network entries of a backend that stopped. It wires before the contexts it informs (messaging, presence,
        // nametags, staff), so its store and toggle are captured here and threaded into their
        // vanish gates during their own wiring; a disabled vanish module leaves those handles null and each consumer
        // degrades to "no one is hidden". On stop the store is cleared so a disable/reload leaves no residual state.
        com.uxplima.uxmessentials.shared.application.networkpresence.TrackNetworkPresence presenceTrack =
                Objects.requireNonNull(links.presenceTrack, "presenceTrack");
        VanishWiring.Wired wired = VanishWiring.wire(
                plugin,
                ctx,
                persistence,
                bus,
                links.presence,
                presenceTrack::retrait,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.onClose(wired::stop);
        links.vanishStore = wired.vanishStore();
        links.vanishToggle = wired.toggleVanish();
        links.vanishLevelResolver = wired.levels();
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanished = wired.vanishStore();
        com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver seeLevels = wired.levels();
        links.hiddenPlayers.bind((target, viewer) -> !target.equals(viewer)
                && !vanished.snapshot().canSee(viewer.uuid(), target.uuid(), seeLevels.seeLevel(viewer)));
        com.uxplima.uxmessentials.teleport.adapter.MutableRequestVisibility requestVisibility = links.requestVisibility;
        if (requestVisibility != null) {
            requestVisibility.bind(new com.uxplima.uxmessentials.teleport.adapter.outbound.VanishRequestVisibility(
                    wired.vanishStore(),
                    com.uxplima.uxmessentials.persistence.vanish.VanishRecordStores.jooq(persistence),
                    wired.levels()));
        }
        links.vanishNetwork = wired.network();
        // A typed player name never tells a sender which server a player they may not see is on.
        PlayerArgument.bindVisibility(new com.uxplima.uxmessentials.vanish.adapter.outbound.VanishArgumentVisibility(
                wired.levels(),
                wired.network(),
                wired.network() != com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore.empty()));
        links.queries.register(
                UxmVanishQuery.class,
                new VanishQueries(
                        wired.vanishStore(), wired.levels(), ctx.kernel().playerLookup()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmVanishActions.class,
                source -> new com.uxplima.uxmessentials.vanish.adapter.outbound.api.VanishActions(
                        wired.toggleVanish(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // Captured for staff (wired last), which binds its VANISH gadget and vanish-on-enter to the one authority.
        links.staffVanishSeam =
                new com.uxplima.uxmessentials.staff.adapter.StaffWiring.VanishSeam(wired.toggleVanish());
    }

    private static void wirePresence(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus) {
        // presence persists only the players' nicks; the per-player PlayerPresence map is transient in-memory state.
        // Vanish lives in its own context (wired earlier), so presence receives that authority's isVanished lookup,
        // overlaid onto its store so the %..._vanished% placeholder and the sleep exclusion reflect the one vanish
        // state, and a vanish-toggle handle for the settings panel; both degrade to no-ops when the vanish module is
        // off. The AFK soft-couple: presence rebinds messaging's MutableAfkStatus (captured during the earlier
        // messaging wiring) to a PresenceAfkStatus over this store so /msg adds the AFK courtesy notice.
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanishStore = links.vanishStore;
        java.util.function.Predicate<java.util.UUID> vanishLookup =
                vanishStore == null ? uuid -> false : vanishStore::isVanished;
        com.uxplima.uxmessentials.vanish.application.ToggleVanish vanishToggle = links.vanishToggle;
        java.util.function.Consumer<com.uxplima.uxmessentials.shared.domain.PlayerRef> vanishToggleHandle =
                vanishToggle == null ? who -> {} : vanishToggle::toggle;
        PresenceWiring.Wired wired = PresenceWiring.wire(
                plugin,
                ctx,
                vanishLookup,
                vanishToggleHandle,
                guiLayouts,
                guiRegistry,
                menus,
                persistence,
                bus,
                links.visibleNetwork);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        // A name joining here takes back a nick another player copied from it while it was free.
        CachingPlayerNameIndex nameIndex = links.nameIndex;
        if (nameIndex != null) {
            resources.onClose(nameIndex.afterStored(wired.nicks()::nameJoined));
        }
        links.placeholders.presence(new StorePresencePlaceholders(wired.store(), wired.clock()));
        links.queries.register(UxmPresenceQuery.class, new PresenceQueries(wired.store()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmPresenceActions.class,
                source -> new com.uxplima.uxmessentials.presence.adapter.outbound.api.PresenceActions(
                        wired.services().markAfk(),
                        wired.store(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        bindAfk(links, new PresenceAfkStatus(wired.store()));
        // Rebind the playtime sampler's AFK seam (captured during the earlier playerstate wiring) to the live
        // presence store, so the sampler splits each player's seconds into active vs AFK. When playerstate is
        // disabled the holder is absent and this is a no-op.
        bindPlaytimeAfk(
                links, new com.uxplima.uxmessentials.playerstate.adapter.outbound.PresenceAfkStatus(wired.store()));
    }

    private static void wireCommunication(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // communication's only durable state is the DB-backed announcement set the /announce editor owns, built
        // over persistence.dsl(); the per-player broadcast opt-out is a switch every backend shares, the sequence
        // counters are transient, and the connection policies, file announcer schedule, and info pages are
        // config-authored content. The announcer rotates over the file config PLUS the enabled store set. It carries
        // no cross-context bridge, so nothing is captured for a later context. The announcer timer on the Scheduler
        // port is stopped on disable.
        // The admin panel and the announcement editor consume the SP0 GUI framework: the data-folder layout loader
        // plus the shared anvil (installed once in wireModules) for the broadcast and editor prompts. /communication
        // gui and the /uxmess gui hub open the admin panel; bare /announce opens the editor.
        AnnouncementStore announcementStore = AnnouncementStores.jooq(persistence);
        com.uxplima.uxmessentials.communication.application.port.AnnouncerSettingsStore announcerSettingsStore =
                AnnouncementStores.settings(persistence);
        CommunicationWiring.Wired wired = CommunicationWiring.wire(
                plugin,
                ctx,
                announcementStore,
                announcerSettingsStore,
                com.uxplima.uxmessentials.persistence.settings.SettingsStores.switches(persistence),
                bus,
                new CommunicationWiring.Network(
                        links.presence, links.networked, Objects.requireNonNull(links.firstJoins, "firstJoins")),
                engineTheme(resources),
                guiLayouts,
                textInput,
                menus,
                menuBindings);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        // The communication PAPI seam reads the same global chat lock /togglechat flips and the per-player announcer
        // subscription /broadcasttoggle flips, so a placeholder matches the live chat state and the player's opt-in.
        links.placeholders.communication(new StoreCommunicationPlaceholders(
                wired.chatLock(), wired.optOutStore(), ChatMetaSources.affixes(plugin.getServer()), HudText::lineFor));
        // communication is genuinely re-readable at runtime: the announcer rotates over a supplier that re-reads the
        // settings each tick, so re-reading the files and re-arming the override loops is enough for the new schedule
        // to take effect. /uxmess reload communication runs the same path /announce reload does.
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "announcer schedule and info pages re-read from disk"));
        resources.onClose(wired::stop);
        // Register the communication admin panel on the /uxmess gui hub, gated by the communication GUI node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "communication",
                com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey.GUI_PANEL_TITLE,
                Material.WRITABLE_BOOK,
                SocialPermissions.COMMUNICATION_GUI,
                (player, viewer) -> wired.adminMenu().open(player)));
    }

    private static void wireHolograms(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // holograms builds its cached jOOQ HologramRepository over persistence.dsl() and its renderer over the
        // uxmLib native-Display API; the holograms / hologram_lines tables ship in the persistence V13 baseline,
        // always applied. Its one cross-context bridge is the leaderboard data-source registry: the economy module
        // (when enabled, wired earlier) publishes a balance provider onto the links, which a leaderboard hologram
        // renders; with economy disabled the registry is empty and a leaderboard reads "(no data)". On wire every
        // stored hologram is spawned (each on its own region thread); on disable they are despawned cleanly.
        LeaderboardProviders leaderboards = new LeaderboardProviders(
                links.balanceLeaderboard == null ? Map.of() : Map.of("balance", links.balanceLeaderboard));
        // The same shared economy bridge npc charges its COST click actions through (captured during economy
        // wiring, which lands long before holograms); absent on a server without economy, so a hologram COST gate
        // is simply skipped there. It is a generic ClickActionEconomy, not an npc handle: holograms reaches no npc.
        // The management GUI consumes the SP0 framework: a GuiText over the shared catalog and the data-folder
        // layout loader (disk-first, then bundled). The list view (built inside HologramsWiring with the
        // repository + use cases) opens for /hologram with no args and from the /uxmess gui hub.
        com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText guiText =
                new com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText(
                        ctx.kernel().messages());
        HologramsWiring.Wired wired = HologramsWiring.wire(
                plugin,
                ctx,
                persistence,
                bus,
                links.network,
                leaderboards,
                Optional.ofNullable(links.npcEconomy),
                guiText,
                engineTheme(resources),
                guiLayouts,
                textInput,
                menus,
                menuBindings,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE),
                links.boards.heads());
        wired.commands().forEach(resources::addCommand);
        resources.worldPhase().run("hologram spawn", wired::spawnStored);
        // A viewer keeps the words they were drawn until the hologram changes, so the catalogue and the theme a
        // reload has just read reach a hologram nobody refreshes only when every hologram is drawn again. A kernel
        // step, so it runs on every reload, and registered after both, so it draws what they have just read.
        resources.addReloadTask(ReloadTask.kernel(
                "hologram words", wired.renderer()::redrawAll, "every hologram drawn again in the new words"));
        // The holograms PAPI seam reads the same cached repository /hologram list shows, so the count placeholder
        // matches the registered hologram total (a server-wide value resolved per request).
        links.placeholders.holograms(new RepositoryHologramsPlaceholders(wired.repository()));
        resources.onClose(links.importTargets.holograms(wired.cache(), wired.view()));
        // Register the holograms management GUI on the /uxmess gui hub, gated by the holograms GUI node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "holograms",
                com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey.HOLOGRAM_GUI_LIST_TITLE,
                org.bukkit.Material.ARMOR_STAND,
                ContentPermissions.HOLOGRAMS_GUI,
                (player, viewer) -> wired.listMenu().open(player)));
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmHologramsQuery.class,
                new com.uxplima.uxmessentials.holograms.adapter.outbound.api.HologramQueries(
                        wired.repository(), ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmHologramsActions.class,
                source -> new com.uxplima.uxmessentials.holograms.adapter.outbound.api.HologramActions(
                        wired.services().create(),
                        wired.services().delete(),
                        wired.services().move(),
                        wired.services().addLine(),
                        wired.services().setLine(),
                        wired.services().removeLine(),
                        wired.services().clickCommand(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().scheduler()));
        resources.onClose(wired::stop);
    }

    private static void wirePlayerwarps(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // player-warps delegates teleport execution to the captured teleport engine exactly as warps does; its
        // cached jOOQ repository over persistence.dsl() is keyed per owner, and the player_warps table ships in
        // the persistence V14 baseline, always applied. It carries no cross-context bridge beyond the engine.
        // The management GUI consumes the SP0 framework (a GuiText over the shared catalog, the data-folder layout
        // loader, an anvil): /pwarp with no args opens an owner-scoped list (a player sees their own warps, an
        // operator holding uxmessentials.pwarp.gui sees and manages everyone's) → per-warp editor, and it
        // registers the /uxmess gui hub entry. The existing /pwarp edit warps-editor reuse is untouched.
        TeleportEngine engine = Objects.requireNonNull(
                links.teleportEngine,
                "playerwarps delegates teleport execution but the teleport engine is unavailable");
        GuiText guiText = new GuiText(ctx.kernel().messages());
        PaidTeleports paid = paidTeleports(ctx, resources);
        PlayerwarpsWiring.Wired wired = PlayerwarpsWiring.wire(
                plugin,
                ctx,
                persistence,
                engine,
                paid,
                bus,
                links.hops,
                links.network.recordedServer(),
                links.warpEditorView,
                links.warpPlayerWarpHandle,
                links.warpPlayerWarpGoTo,
                links.warpTeleportRegistry,
                guiText,
                guiLayouts,
                textInput,
                guiRegistry,
                menus,
                menuBindings,
                links.economyProvider,
                links.economyCurrencies,
                links.economyBackends,
                links.economyAllowsNonAtomicRecurring);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.worldPhase().run("player-warp legacy migration", wired.legacyMigration());
        // The player-warps PAPI seam reads the same cached repository and count-limit quota the /pwarp commands
        // hold, so a placeholder matches what /setpwarp enforces and the /pwarps list shows.
        links.placeholders.playerwarps(new RepositoryPlayerwarpsPlaceholders(wired.repository(), wired.quota()));
        resources.onClose(links.importTargets.playerWarps(wired.cache()));
        links.queries.register(
                UxmPlayerWarpsQuery.class,
                new PlayerWarpQueries(
                        wired.repository(),
                        wired.browse(),
                        wired.quota(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmPlayerWarpsActions.class,
                source -> new com.uxplima.uxmessentials.playerwarps.adapter.outbound.api.PlayerWarpActions(
                        wired.setPlayerWarp(),
                        wired.editPlayerWarp(),
                        wired.archivePlayerWarp(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().scheduler()));
        // Arm the background sweeps (each a no-op when its sub-group is off), and halt them on disable/reload so no
        // orphaned off-tick task survives.
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
    }

    private static void wireScoreboard(
            JavaPlugin plugin,
            ModuleContext ctx,
            CloseableResources resources,
            ContextLinks links,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            Menus menus) {
        // scoreboard persists nothing: the per-player "hidden" bit is PDC-backed (survives relog) and the sidebar /
        // tablist content is config-authored under modules/scoreboard/config.conf. The renderer owns only its packet
        // objective and never replaces Bukkit's per-player scoreboard, so nametag teams and other scoreboard data stay
        // intact. The render timer on the Scheduler port is stopped and every owned objective torn down on disable.
        // The settings panel consumes
        // the SP0 GUI framework (a GuiText over the shared catalog, the data-folder layout loader) and registers its
        // /uxmess gui hub entry; /scoreboard gui opens the same single-toggle panel, gated on the GUI node.
        ScoreboardWiring.Wired wired = ScoreboardWiring.wire(plugin, ctx, guiLayouts, menus);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The scoreboard PAPI seam reads the same PDC-backed "hidden" bit the /scoreboard toggle flips, so the
        // scoreboard_visible placeholder matches whether the player actually sees the sidebar in game.
        links.placeholders.scoreboard(new StoreScoreboardPlaceholders(wired.visibility(), wired.renderer()));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "boards and animations re-read; online sidebars refreshed"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        // Register the scoreboard settings panel on the /uxmess gui hub, gated by the player-facing GUI node.
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "scoreboard",
                com.uxplima.uxmessentials.scoreboard.domain.ScoreboardMessageKey.GUI_TITLE,
                Material.PAINTING,
                ContentPermissions.SCOREBOARD_GUI,
                (player, viewer) -> wired.settingsView().open(player, viewer)));
        // The published sidebar surface: the same preference /scoreboard flips, and the same renderer, so a
        // consumer that brings a redraw forward or puts the board away is doing what the command does.
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmScoreboardQuery.class,
                new com.uxplima.uxmessentials.scoreboard.adapter.outbound.api.ScoreboardQueries(
                        wired.visibility(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler(),
                        wired.renderer()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmScoreboardActions.class,
                source -> new com.uxplima.uxmessentials.scoreboard.adapter.outbound.api.ScoreboardActions(
                        wired.toggle(),
                        wired.visibility(),
                        wired.renderer(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
    }

    private static void wireBossBar(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        // bossbar persists nothing in the database: a player's choice to hide their bars is kept on the player and
        // an announcement lives in memory. The bars are config-authored under modules/bossbar/config.conf; the refresh
        // loop is stopped and every bar taken off every screen on disable.
        com.uxplima.uxmessentials.bossbar.adapter.BossBarWiring.Wired wired =
                com.uxplima.uxmessentials.bossbar.adapter.BossBarWiring.wire(plugin, ctx);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "bars and animations re-read; online boss bars redrawn"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        // The placeholders, the published query and the published actions read and write the same choice, screen
        // and announcements /bossbars does, so a consumer and a staff member never disagree about a player's bars.
        links.placeholders.bossBar(new com.uxplima.uxmessentials.shared.adapter.outbound.papi.StoreBossBarPlaceholders(
                wired.visibility(), wired.renderer()));
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmBossBarQuery.class,
                new com.uxplima.uxmessentials.bossbar.adapter.outbound.api.BossBarQueries(
                        wired.bars(),
                        wired.visibility(),
                        wired.renderer(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmBossBarActions.class,
                source -> new com.uxplima.uxmessentials.bossbar.adapter.outbound.api.BossBarActions(
                        wired.toggle(),
                        wired.visibility(),
                        wired.renderer(),
                        wired.announcements(),
                        wired.bars(),
                        wired.renderTask()::refreshNow,
                        java.time.Instant::now,
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
    }

    private static void wireTablist(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        // tablist persists nothing: the header/footer content is config-authored under modules/tablist/config.conf. It
        // carries no cross-context bridge (its only collaborators are the shared Scheduler and log ports) so nothing
        // is captured for a later context, and the tablist is always-on (no per-player toggle) so it publishes no
        // command. The renderer dogfoods uxmlib-hud's Tablist; the render timer on the Scheduler port is stopped and
        // every active header/footer cleared on disable.
        TablistWiring.Wired wired = TablistWiring.wire(plugin, ctx);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The one published verb: the refresh timer's own pass, brought forward for a single viewer. Nothing outside
        // the module owns a row it could set, so there is nothing else honest to offer.
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmTablistActions.class,
                source -> new com.uxplima.uxmessentials.tablist.adapter.outbound.api.TablistActions(
                        wired.renderer(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // Which format a player's tab is drawn from, read off what the renderer last painted so a chat prefix or a
        // hologram line can agree with the tab the player is looking at.
        links.placeholders.tablist(new RendererTablistPlaceholders(wired.renderer()));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "formats, layout rows and animations re-read; online tabs refreshed"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
    }

    private static void wireNametags(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        // nametags persists nothing: the per-wearer formats are config-authored under modules/nametags/config.conf. It
        // soft-couples to presence (vanish-aware viewer culling through Bukkit's canSee graph, degrading to "everyone
        // can see everyone" with presence off). Its one cross-context handle is the shared PlayerTeamCoordinator:
        // the presenter hides a wearer's vanilla above-head name through it while the custom nametag is live. The
        // nametag is always-on (no per-player toggle) so it publishes no command. Rendering goes through uxmLib's
        // packet NametagRenderer: per-viewer spawn/metadata/remove bundles with no real entity, and a per-wearer
        // refresh loop the lib owns. On disable the reconcile timer on the Scheduler port is stopped and
        // presenter.removeAll() restores every online wearer's vanilla name, sends every wearer's remove packets, and
        // cancels each lib refresh task, so a disable/reload leaves no orphan.
        // The vanish gate reads the one vanish authority captured during vanish wiring (which lands before nametags),
        // or degrades to ALWAYS_VISIBLE ("everyone can see everyone") when the vanish module is disabled.
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanishStore = links.vanishStore;
        com.uxplima.uxmessentials.nametags.application.port.NametagVanish vanish = vanishStore == null
                ? com.uxplima.uxmessentials.nametags.application.port.NametagVanish.ALWAYS_VISIBLE
                : new com.uxplima.uxmessentials.nametags.adapter.outbound.AuthorityNametagVanish(
                        vanishStore, java.util.Objects.requireNonNull(links.vanishLevelResolver));
        NametagsWiring.Wired wired = NametagsWiring.wire(plugin, ctx, vanish, links.teams);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The one published verb: the reconcile pass for a single wearer, which re-selects the format before it
        // redraws. Removing a nametag from outside would last until the next pass, so it is not offered.
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmNametagActions.class,
                source -> new com.uxplima.uxmessentials.nametags.adapter.outbound.api.NametagActions(
                        wired.presenter(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        // The same read for the nametag: the format the wearer is actually shown from, not the one a re-selection
        // would pick.
        links.placeholders.nametags(new PresenterNametagsPlaceholders(wired.presenter()));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "formats and animations re-read; online nametags refreshed"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
    }

    private static void wireNpc(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            GuiLayouts guiLayouts,
            ManagementGuiRegistry guiRegistry,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings) {
        // npc builds its cached jOOQ NpcRepository over persistence.dsl() and its renderer over the uxmLib NPC
        // packet stack; the npc table ships in the persistence V38 baseline, always applied. Its one cross-context
        // edge is soft: a COST click action charges through the economy bridge captured during economy wiring (npc
        // lands after economy), absent on a server without economy so the gate is simply skipped. A fake-player NPC
        // has no real entity: each viewer is sent a spawn (then its tab entry is hidden), range-culled and
        // re-evaluated on a per-second global refresh and on join/quit/world-change. On wire every stored NPC is
        // shown to the online viewers in range; on disable the refresh timer is cancelled and every shown fake
        // player is removed from every viewer so a reload re-spawns cleanly with no ghost. The management GUI
        // consumes the SP0 framework (a GuiText over the shared catalog, the data-folder layout loader, an anvil)
        // and registers its /uxmess gui hub entry; /npc with no args opens the same list, gated on the GUI node.
        GuiText guiText = new GuiText(ctx.kernel().messages());
        NpcWiring.Wired wired = NpcWiring.wire(
                plugin,
                ctx,
                persistence,
                bus,
                links.network,
                Optional.ofNullable(links.npcEconomy),
                guiText,
                engineTheme(resources),
                guiLayouts,
                textInput,
                guiRegistry,
                menus,
                menuBindings,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.worldPhase().run("npc spawn", wired::spawnStored);
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmNpcQuery.class,
                new com.uxplima.uxmessentials.npc.adapter.outbound.api.NpcQueries(
                        wired.repository(), ctx.kernel().scheduler()));
        // The published skin verb names an account rather than a base64 texture, and resolves it through the same
        // server-wide lookup /npc skin uses, so it works on an offline-mode server too.
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmNpcActions.class,
                source -> new com.uxplima.uxmessentials.npc.adapter.outbound.api.NpcActions(
                        wired.repository(),
                        wired.services().create(),
                        wired.services().delete(),
                        wired.services().moveTo(),
                        wired.services().skin(),
                        wired.services().displayName(),
                        wired.services().command(),
                        ctx.kernel().skins(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().worldLookup(),
                        ctx.kernel().scheduler()));
        // How many NPCs a player owns against the quota /npc create resolves, read off the same cached repository
        // so a HUD refresh is an in-memory walk rather than a query.
        links.placeholders.npc(wired.placeholders());
        resources.onClose(wired::stop);
    }

    private static void wireStaff(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // staff persists the captured loadout through the jOOQ StaffLoadoutRepository over persistence.dsl() (the
        // staff_loadout table ships in the persistence V29 baseline, always applied), the item-loss-safe net, so
        // a crash mid-mode leaves the real loadout recoverable. It wires last, so it binds its three soft-couple
        // holders to the presence/playerstate/messaging seams captured during those contexts' wiring; a seam is
        // absent when its source module is disabled, leaving that gadget or staff chat on NONE (degrade, not fail).
        // On stop it exits every staff member still in staff mode, restoring their real loadout so a disable/reload
        // never strands anyone in the gadget hotbar.
        StaffWiring.StaffSeams seams = new StaffWiring.StaffSeams(
                Optional.ofNullable(links.staffVanishSeam),
                Optional.ofNullable(links.staffOpenContainer),
                Optional.ofNullable(links.staffAudience),
                Optional.ofNullable(links.staffModerationFreeze),
                Optional.ofNullable(links.staffTeleport));
        // The in-process bus is the concrete publisher so the enter/exit alert subscriber can be registered here
        // and unsubscribed on stop (the kernel port exposes only publish). With messaging off no alert is wired.
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
        StaffWiring.Wired wired = StaffWiring.wire(
                plugin, ctx, persistence, bus, seams, events, guiRegistry, menus, menuBindings, links.visibleNetwork);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        // The staff PAPI seam reads the same staff-mode marker the /staffmode use cases hold and counts the online
        // staff-member holders the /stafflist roster shows, so a placeholder matches what the player sees in game.
        links.placeholders.staff(
                new StaffStaffPlaceholders(wired.services().store(), plugin.getServer(), links.visibleNetwork));
        // Read-only: entering staff mode swaps a real inventory for a loadout, which only the module can undo,
        // so who is on duty is published and turning it on is not.
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmStaffQuery.class,
                new com.uxplima.uxmessentials.staff.adapter.outbound.api.StaffQueries(
                        wired.services().store()));
        resources.onClose(wired::stop);
    }

    private static void wireVote(
            JavaPlugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links,
            Bus bus,
            ManagementGuiRegistry guiRegistry,
            Menus menus,
            MenuBindings menuBindings) {
        // vote builds its counter-cached jOOQ VoteRepository over persistence.dsl() (the vote_party counter and
        // vote_queue offline reward batches ship in the persistence V15 baseline, always applied), the console
        // reward dispatcher on the global region thread, and the online audience for the party rewards and
        // thank-you broadcast. It syncs the server-wide party counter through the bus handle, a counter
        // mutation here announces a VoteCounterChanged, a remote one drops the cached counter, and a remote
        // VotePartyFired echoes the party announcement and pays the players online here, but carries no
        // cross-context bridge.
        // The reflective Votifier listener self-registers behind a plugin-present guard on start and is dropped
        // on disable, so the module runs unchanged whether or not Votifier is installed. The repository and
        // threshold are surfaced for the PAPI vote placeholder seam registered after all contexts have wired.
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
        VoteWiring.Wired wired = VoteWiring.wire(
                plugin,
                ctx,
                persistence,
                events,
                bus,
                guiRegistry,
                menus,
                menuBindings,
                (player, votes) -> links.boards.add(player, "votes", votes),
                links.network.transport() == NetworkConfig.Transport.BOTH,
                links.presence,
                Objects.requireNonNullElse(resources.bedrock(), BedrockDetector.NONE));
        // Every vote is counted on the votes board; its all-time board reads the stored tallies, so a reset shows.
        // The windows open when the board first runs start from the tallies, counted in the server's own zone like
        // the vote module counts them.
        links.boards.held(
                "votes",
                () -> {
                    Map<java.util.UUID, Long> totals = new java.util.HashMap<>();
                    wired.repository().allTotals().forEach((player, tally) -> {
                        if (tally.alltime() > 0) {
                            totals.put(player, tally.alltime());
                        }
                    });
                    return totals;
                },
                true,
                Long::toString);
        links.boards.seed("votes", periods -> {
            java.time.Instant now = java.time.Instant.now();
            java.time.ZoneId zone = java.time.ZoneId.systemDefault();
            Map<java.util.UUID, Map<com.uxplima.uxmlib.board.BoardPeriod, Long>> scores = new java.util.HashMap<>();
            wired.repository().allTotals().forEach((player, tally) -> {
                Map<com.uxplima.uxmlib.board.BoardPeriod, Long> held =
                        new java.util.EnumMap<>(com.uxplima.uxmlib.board.BoardPeriod.class);
                periods.forEach(period -> held.put(
                        period,
                        tally.countIn(
                                com.uxplima.uxmessentials.vote.domain.VotePeriod.valueOf(period.name()), now, zone)));
                scores.put(player, held);
            });
            return scores;
        });
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        // Resolve leaderboard UUIDs to display names for votes_top_<period>_<n>_name, the same lookup
        // /vote top uses, so the placeholder shows a name, not the UUID the repository stores.
        com.uxplima.uxmessentials.shared.application.port.PlayerLookup lookup =
                ctx.kernel().playerLookup();
        java.util.function.Function<java.util.UUID, String> nameResolver = uuid -> lookup.findByUuid(uuid)
                .map(com.uxplima.uxmessentials.shared.domain.PlayerRef::name)
                .orElse(uuid.toString().toLowerCase(java.util.Locale.ROOT));
        links.placeholders.vote(
                new RepositoryVotePlaceholders(wired.repository(), wired.partyThreshold(), nameResolver));
        links.queries.register(
                UxmVoteQuery.class,
                new VoteQueries(wired.repository(), lookup, ctx.kernel().scheduler(), wired.partyThreshold()));
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmVoteActions.class,
                source -> new com.uxplima.uxmessentials.vote.adapter.outbound.api.VoteActions(
                        wired.apiWrites(), lookup, ctx.kernel().scheduler(), source));
    }

    /**
     * The traits this backend announces for {@code player}: the level they are vanished at, when the vanish module
     * runs, and whether they hold the staff marker node.
     */
    private static com.uxplima.uxmessentials.shared.domain.PresenceTraits presenceTraits(
            Server server, ContextLinks links, com.uxplima.uxmessentials.shared.domain.PlayerRef player) {
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanish = links.vanishStore;
        int hidden = vanish == null
                ? com.uxplima.uxmessentials.shared.domain.PresenceTraits.VISIBLE
                : vanish.levelOf(player.uuid())
                        .map(com.uxplima.uxmessentials.vanish.domain.VanishLevel::level)
                        .orElse(com.uxplima.uxmessentials.shared.domain.PresenceTraits.VISIBLE);
        Player online = server.getPlayer(player.uuid());
        boolean staff = online != null
                && online.hasPermission(
                        com.uxplima.uxmessentials.shared.application.permission.SocialPermissions.STAFF_MEMBER);
        return new com.uxplima.uxmessentials.shared.domain.PresenceTraits(hidden, staff);
    }

    /** Cross-context handles captured during wiring so a dependent context reaches its prerequisite. */
    private static final class ContextLinks {
        // The stored containers of players not on this server, while the playerstate module tracks their logins.
        private volatile com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage offlineStorage =
                com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage.unavailable();
        // The stored skins of the skin module, for a head drawn from a texture; none while that module is off.
        private volatile HeadTextures.StoredSkins storedSkins = HeadTextures.StoredSkins.none();
        // The peer backends live by their heartbeats; a cross-server trade invite waits for each to answer.
        private java.util.function.Supplier<java.util.Set<String>> livePeers = java.util.Set::of;
        // Whether the uxmEssentials proxy plugin answers on the bus now, which is when it can confirm a switch.
        private java.util.function.BooleanSupplier proxyAnswering = () -> false;
        // Whether this backend is part of a network (network.enabled), which is when a jail can be on another one.
        private boolean networked;
        // The name index behind the lookup port, told when a joining player's name is stored.
        private @Nullable CachingPlayerNameIndex nameIndex;
        // The players of the other backends a viewer may see; none until the network view is built at wiring start.
        private com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork visibleNetwork =
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.NONE;
        // What this backend announces of its players; vanish tells it when someone vanishes or reappears.
        private com.uxplima.uxmessentials.shared.application.networkpresence.@org.jspecify.annotations.Nullable TrackNetworkPresence
                presenceTrack;
        // Whether a joining player is new to the network, for the first-join lines and kits; set before any module.
        private com.uxplima.uxmessentials.shared.application.@org.jspecify.annotations.Nullable FirstJoins firstJoins;
        // The shared target picker, built and registered at enable before any module wires; moderation and the
        // economy admin GUI open it rather than each building one of their own.
        private com.uxplima.uxmessentials.shared.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerPickerView
                playerPicker;
        private @org.jspecify.annotations.Nullable TeleportEngine teleportEngine;
        // The live economy provider and default currency, captured during economy wiring (which lands after
        // worlds). worlds resolves them lazily at fee-charge time, so a null here simply means "free worlds".
        private com.uxplima.uxmessentials.economy.application.port.@org.jspecify.annotations.Nullable EconomyProvider
                economyProvider;
        private com.uxplima.uxmessentials.economy.domain.@org.jspecify.annotations.Nullable Currency economyCurrency;
        // The currency + backend registries a warp fee resolves through: player-warps builds its jOOQ economy
        // bridge over these plus the live provider, so a null here (economy disabled) leaves a priced warp free.
        private com.uxplima.uxmessentials.economy.domain.@org.jspecify.annotations.Nullable CurrencyRegistry
                economyCurrencies;
        private com.uxplima.uxmessentials.economy.application.port.@org.jspecify.annotations.Nullable CurrencyBackendRegistry
                economyBackends;
        // The economy module's allow-nonatomic-recurring, which player-warp rent asks before its sweep starts.
        private boolean economyAllowsNonAtomicRecurring;
        private @org.jspecify.annotations.Nullable WarpEconomy warpEconomy;
        private @org.jspecify.annotations.Nullable KitEconomy kitEconomy;
        // The shared kit claims and daily reward stamps on a network (network.enabled); empty on a single server,
        // where kits and the daily reward keep them in PDC.
        private Optional<com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims> networkClaims =
                Optional.empty();
        private Optional<com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger> dailyRewards =
                Optional.empty();
        // The database record of one-time kit claims. On a single server the kits module stamps the claims it holds
        // for a player (an import's) into their PDC as they join.
        private com.uxplima.uxmessentials.shared.application.port.@org.jspecify.annotations.Nullable PlayerClaimLedger
                claimLedger;
        // The kit resets a single server keeps for a player who was offline, applied as they next join.
        private com.uxplima.uxmessentials.kits.application.port.@org.jspecify.annotations.Nullable PendingKitResets
                kitResets;
        // Lines kept for players who were not online when they were meant for them.
        private com.uxplima.uxmessentials.shared.application.port.@org.jspecify.annotations.Nullable PlayerNotices
                playerNotices;
        private @org.jspecify.annotations.Nullable HomeEconomy homeEconomy;
        private com.uxplima.uxmessentials.vaults.application.port.@org.jspecify.annotations.Nullable VaultEconomy
                vaultEconomy;
        private @org.jspecify.annotations.Nullable ClickActionEconomy npcEconomy;
        private com.uxplima.uxmessentials.holograms.application.port.@org.jspecify.annotations.Nullable LeaderboardProvider
                balanceLeaderboard;
        private @org.jspecify.annotations.Nullable MutableMutePolicy mutePolicy;
        private @org.jspecify.annotations.Nullable MutableAfkStatus afkStatus;
        private com.uxplima.uxmessentials.playerstate.adapter.outbound.@org.jspecify.annotations.Nullable MutablePlaytimeAfkStatus
                playtimeAfkStatus;
        private @org.jspecify.annotations.Nullable MutableJailGate jailGate;
        // Whom a player has ignored for everything and who is vanished from whom, read by teleport requests and trade,
        // which wire before messaging and vanish bind these.
        private final com.uxplima.uxmessentials.shared.adapter.outbound.MutableRequestIgnores requestIgnores =
                new com.uxplima.uxmessentials.shared.adapter.outbound.MutableRequestIgnores();
        private final com.uxplima.uxmessentials.shared.adapter.outbound.MutableHiddenPlayers hiddenPlayers =
                new com.uxplima.uxmessentials.shared.adapter.outbound.MutableHiddenPlayers();
        // The vanish seam cross-server teleport requests are judged with, rebound when vanish wires after teleport.
        private com.uxplima.uxmessentials.teleport.adapter.@org.jspecify.annotations.Nullable MutableRequestVisibility
                requestVisibility;
        private @org.jspecify.annotations.Nullable MutableHomeRespawnLocator homeRespawnLocator;
        private @org.jspecify.annotations.Nullable MutableWarpRespawnLocator warpRespawnLocator;
        private java.util.function.@org.jspecify.annotations.Nullable Function<
                        com.uxplima.uxmessentials.shared.domain.WorldRef,
                        Optional<com.uxplima.uxmessentials.shared.domain.Position>>
                spawnResolver;
        private com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable WarpEditorView
                warpEditorView;
        private com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerWarpRepositoryHandle
                warpPlayerWarpHandle;
        private com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerWarpGoToHandle
                warpPlayerWarpGoTo;
        private com.uxplima.uxmessentials.warps.adapter.@org.jspecify.annotations.Nullable WarpTeleportRegistry
                warpTeleportRegistry;
        // The single vanish authority, captured during vanish wiring (which lands before the contexts it informs).
        // The messaging/nametags vanish gates read the store; the presence overlay + settings panel and staff-mode
        // vanish route through the toggle. Both are null when the vanish module is disabled, degrading each consumer.
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable VanishStore
                vanishStore;
        private com.uxplima.uxmessentials.vanish.application.@org.jspecify.annotations.Nullable ToggleVanish
                vanishToggle;
        // The see/use level resolver, captured with the store so the messaging/nametags gates read the same layered
        // see level the world does. Null when the vanish module is disabled (the gates degrade to fully-visible).
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable VanishLevelResolver
                vanishLevelResolver;
        // Who is vanished on the other backends, captured with the store so the messaging gate hides a player vanished
        // elsewhere. Null when the vanish module is disabled.
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable NetworkVanishStore
                vanishNetwork;
        // The live trade registry, captured during trade wiring so the relational trade placeholders can read it
        // after every module has wired. Null when the trade module is disabled, which reads as "nobody is trading".
        private @org.jspecify.annotations.Nullable TradeSessions tradeSessions;
        // The soft-couple seams staff binds when it wires (it lands last). Each is captured during the source
        // context's wiring and left null when that context is disabled, so staff degrades the matching gadget or
        // staff chat to a no-op rather than failing.
        private com.uxplima.uxmessentials.staff.adapter.StaffWiring.@org.jspecify.annotations.Nullable VanishSeam
                staffVanishSeam;
        private com.uxplima.uxmessentials.playerstate.application.@org.jspecify.annotations.Nullable OpenContainer
                staffOpenContainer;
        private com.uxplima.uxmessentials.messaging.application.port.@org.jspecify.annotations.Nullable StaffAudience
                staffAudience;
        private com.uxplima.uxmessentials.staff.adapter.StaffWiring.@org.jspecify.annotations.Nullable ModerationFreezeSeam
                staffModerationFreeze;
        private com.uxplima.uxmessentials.staff.adapter.StaffWiring.@org.jspecify.annotations.Nullable TeleportSeam
                staffTeleport;
        private com.uxplima.uxmessentials.moderation.application.@org.jspecify.annotations.Nullable TempBan
                securityLockoutBan;
        private com.uxplima.uxmessentials.security.adapter.@org.jspecify.annotations.Nullable SecureEntryInput
                securityEntryInput;
        // The PlaceholderAPI read seams, filled by each enabled context that contributes placeholders.
        private final PlaceholderContexts.Builder placeholders = PlaceholderContexts.builder();
        // The leaderboards every module that ranks something defines as it wires, built once they all have.
        private final com.uxplima.uxmessentials.shared.adapter.outbound.board.EssentialsBoards boards =
                new com.uxplima.uxmessentials.shared.adapter.outbound.board.EssentialsBoards();
        // The published read surfaces, filled the same way and for the same reason: a context that never wires
        // registers nothing, so the developer API answers "that module is off" rather than "no data". Handed in
        // rather than created here, because the API front door is published to other plugins before any context
        // wires and has to hold the same instance the contexts fill.
        private final com.uxplima.uxmessentials.shared.adapter.outbound.api.QueryContexts queries;
        // The published write surfaces, held for the same reason and filled the same way.
        private final com.uxplima.uxmessentials.shared.adapter.outbound.api.ActionContexts actions;
        // The one audit channel, so every module that writes a line writes it where the Discord bridge hears it.
        private final AuditChannel auditChannel;
        // Which backend each online player is on; a context that names a player asks it before offline data.
        private final NetworkPresence presence;
        // The cross-server hop every kind that sends players across the proxy registers into.
        private final CrossServerHops hops;
        // The caches the importer writes through, each set by its module as it wires and withdrawn through the
        // module's resources, so a module that fails part way leaves its slot empty and the importer falls back
        // to the database for that kind.
        private final ImportTargets importTargets;
        // The root network block, read once: a module's own config is scoped to its subtree, where it is absent.
        private final NetworkConfig network;

        private ContextLinks(
                AuditChannel auditChannel,
                com.uxplima.uxmessentials.shared.adapter.outbound.api.QueryContexts queries,
                com.uxplima.uxmessentials.shared.adapter.outbound.api.ActionContexts actions,
                NetworkPresence presence,
                CrossServerHops hops,
                ImportTargets importTargets,
                NetworkConfig network) {
            this.auditChannel = auditChannel;
            this.queries = queries;
            this.actions = actions;
            this.presence = presence;
            this.hops = hops;
            this.importTargets = importTargets;
            this.network = network;
        }
        // Built once for packet-backed nametag presenters. Inert until a nametag hide call marks a player.
        private final PlayerTeamCoordinator teams = new PlayerTeamCoordinator();
    }

    /**
     * The charge receipt the economy seams wired here report through. Each of them debits as a side effect of
     * something else the player asked for, so without it the money leaves with no word for it and only a balance
     * nobody was watching records that it happened.
     */
    private static Optional<com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts> receipts(
            ModuleContext ctx) {
        return Optional.of(new com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts(
                ctx.kernel().messages(), ctx.kernel().messageSink()));
    }

    private static boolean skippedByCapability(FeatureModule module, ModuleContext ctx, Logger log) {
        LoadCondition condition = module.loadCondition();
        Optional<String> unmet = condition.unmetReason(ctx);
        if (unmet.isPresent()) {
            log.warning("module " + module.id() + " skipped, " + unmet.get());
            return true;
        }
        return false;
    }

    /** The per-module wiring body, isolated behind an interface so the load policy is testable on its own. */
    @FunctionalInterface
    interface ModuleLoader {
        void load(FeatureModule module);
    }

    /**
     * Loads each module inside its own fault boundary. A module that throws while starting or wiring is rolled
     * back to the checkpoint taken before it ran and skipped, leaving every sibling module, and the plugin,
     * up; the failure is logged with its cause. A capability-skipped module registers nothing, so its clean
     * skip inside the loader needs no rollback.
     */
    static void loadModulesIsolated(
            Iterable<FeatureModule> modules, CloseableResources resources, Logger log, ModuleLoader loader) {
        for (FeatureModule module : modules) {
            CloseableResources.Scope scope = resources.openScope();
            try {
                loader.load(module);
            } catch (RuntimeException failure) {
                resources.rollbackTo(scope);
                log.log(
                        Level.SEVERE,
                        "module " + module.id() + " failed to load. Skipped; other modules unaffected",
                        failure);
            }
        }
    }

    private static void startModule(FeatureModule module, ModuleContext ctx, CloseableResources resources, Logger log) {
        // Migrations for every enabled, loadable module were applied up front when the persistence layer
        // opened (see KernelWiring.openPersistence). A disabled module contributes no location, so its
        // tables stay absent. By the time start() runs the schema is already in place.
        long startedAt = System.nanoTime();
        module.start(ctx);
        long loadMillis = (System.nanoTime() - startedAt) / 1_000_000L;
        resources.onClose(module::stop);
        log.info("module " + module.id() + " loaded in " + loadMillis + " ms");
    }
}
