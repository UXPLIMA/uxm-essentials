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
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrailListener;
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

@NullMarked
public final class PluginModule {

    private static final int DEFAULT_NAME_INDEX_SIZE = 50_000;

    private static final java.time.Duration MUTE_REFRESH = java.time.Duration.ofSeconds(60);

    private PluginModule() {}

    private static EngineTheme engineTheme(CloseableResources resources) {
        return Objects.requireNonNull(resources.engineTheme(), "engineTheme");
    }

    @SuppressWarnings("removal")
    private static void registerLegacyMenuApi(
            JavaPlugin plugin, MenuBindings bindings, ItemRenderer renderer, IconProviderRegistry icons) {
        MenuApi legacy = new MenuApiImpl(bindings, renderer, icons);
        plugin.getServer().getServicesManager().register(MenuApi.class, legacy, plugin, ServicePriority.Normal);
    }

    public static CloseableResources wire(JavaPlugin plugin) {
        Logger log = plugin.getLogger();
        CloseableResources resources = new CloseableResources(log);
        resources.worldPhase(new WorldPhase(plugin.getServer(), log));
        return closeOnFailure(resources, () -> wireUnchecked(plugin, resources));
    }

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
        Path themeFolder = plugin.getDataFolder().toPath();
        EngineTheme engineTheme = new EngineTheme(themeFolder);
        ModuleRegistry registry = new DefaultModuleRegistry();
        Persistence persistence = KernelWiring.openPersistence(plugin, config, kernelLog, registry);
        resources.onClose(persistence::close);
        boolean networked = NetworkConfig.from(config).enabled();
        KernelWiring.Kernel wiredKernel = KernelWiring.wire(
                plugin,
                config,
                kernelLog,
                engineTheme,
                networked ? Optional.of(ClaimLedgers.claims(persistence)) : Optional.empty());
        KernelPorts kernel = wiredKernel.ports();
        ManagementGuiRegistry guiRegistry = new ManagementGuiRegistry();
        resources.addReloadTask(ReloadTask.kernel("config", config::reload, "re-read from disk"));
        resources.engineTheme(engineTheme);
        resources.addReloadTask(ReloadTask.kernel(
                "theme",
                () -> {
                    engineTheme.reload();
                    StyleTags.use(engineTheme.get());
                },
                "colours re-read from disk"));
        resources.addReloadTask(
                ReloadTask.kernel("messages", wiredKernel.catalog()::reload, "catalogs re-read from disk"));
        resources.gateBinding(new GateBinding(kernel.messages()));
        resources.localeBinding(new LocaleBinding(wiredKernel.resolver(), kernel.messages(), kernel.log()));
        resources.usageBinding(new UsageBinding(kernel.messages()));

        wiredKernel.networkClaims().ifPresent(claims -> {
            com.uxplima.uxmessentials.shared.adapter.inbound.ledger.NetworkClaimsListener listener =
                    new com.uxplima.uxmessentials.shared.adapter.inbound.ledger.NetworkClaimsListener(
                            claims,
                            new com.uxplima.uxmessentials.shared.adapter.outbound.ledger.PdcLocalClaims(plugin),
                            kernel.scheduler(),
                            kernel.log());
            resources.addListener(listener);
            listener.adoptOnline(plugin.getServer().getOnlinePlayers());
            resources.onClose(() -> claims.drain(java.time.Duration.ofSeconds(10)));
        });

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
            if (serverPlayers.recordAll() > 0) {
                nameIndex.rereadSharedNames();
            }
        });
        resources.addListener(new PlayerNameRecordingListener(nameIndex));
        resources.addListener(new OnlinePlayerIndexListener(wiredKernel.online()));
        resources.addListener(new NameCaseEvidenceListener(wiredKernel.nameCase()));
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            wiredKernel
                    .online()
                    .joined(com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(online), online);
        }

        BusWiring.Wired bus = BusWiring.wire(plugin, config, kernel.scheduler(), kernel.log());
        resources.onClose(bus::stop);
        NetworkPresenceWiring.Wired networkPresence = NetworkPresenceWiring.wire(
                bus.bus(),
                NetworkConfig.from(config),
                nameIndex,
                wiredKernel.nameCase(),
                kernel.scheduler(),
                kernel.log());
        resources.onClose(networkPresence::stop);
        PlayerArgument.bind(kernel.playerLookup(), networkPresence.presence());
        resources.onClose(PlayerArgument::unbind);
        resources.addListener(new NetworkPresenceListener(networkPresence.track()));
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            networkPresence
                    .track()
                    .joined(new com.uxplima.uxmessentials.shared.domain.PlayerRef(
                            online.getUniqueId(), online.getName()));
        }

        Integrations hooks = Integrations.resolveWhenLoaded(
                plugin,
                new SystemLoggerBridge(plugin.getName(), kernel.log()),
                List.of(new VaultEconomyHook(), new VaultPermissionHook(), new HeadDatabaseHook(kernel.log())));
        resources.hooks(hooks);

        GuiText guiText = new GuiText(kernel.messages());
        MenuBindings menuBindings = new MenuBindings();
        IconProviderRegistry runtimeIcons = new IconProviderRegistry();
        ItemRenderer menuItemRenderer = new ItemRenderer(
                guiText,
                engineTheme,
                menuBindings.placeholders(),
                IconProviders.full(plugin.getServer(), EngineLog.of(kernel.log()), hooks.capability(HeadQuery.class))
                        .withRuntime(runtimeIcons));
        MenuRenderer menuRenderer =
                new MenuRenderer(menuItemRenderer, menuBindings.conditions(), menuBindings.contents());
        registerLegacyMenuApi(plugin, menuBindings, menuItemRenderer, runtimeIcons);
        kernel.log().info("event=menu_api_registered");
        QueryContexts queries = QueryContexts.empty();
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
        AuditChannel auditChannel = new AuditChannel(kernel.log());
        plugin.getServer().getServicesManager().register(AuditFeed.class, auditChannel, plugin, ServicePriority.Normal);
        resources.onClose(() -> plugin.getServer().getServicesManager().unregister(AuditFeed.class, auditChannel));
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
        EditorRenderer menuEditorRenderer = new EditorRenderer(guiText, engineTheme);
        LastMenu lastMenu = new LastMenu();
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
        resources.addListener(new MenuAntiDupeListener(EngineLog.of(kernel.log())));
        long menuClickCooldownMs =
                config.scoped(ModuleId.of("custommenus").configRoot()).getLong("click-cooldown-ms", 0L);
        AtomicReference<TextInput> menuTextInputRef = new AtomicReference<>();
        MenuTextPrompt menuTextPrompt = MenuTextPrompt.through(menuTextInputRef::get);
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
        boolean allowMenuConsole =
                config.scoped(ModuleId.of("custommenus").configRoot()).getBoolean("allow-console", false);
        boolean allowMenuOp =
                config.scoped(ModuleId.of("custommenus").configRoot()).getBoolean("allow-op", allowMenuConsole);
        ServerConnector menuServerConnector = new BukkitServerConnector(plugin, kernel.log());
        resources.serverConnector(menuServerConnector);
        MenuVocabulary.registerActions(menuBindings, menus, allowMenuConsole, kernel.log());
        InputActions.register(menuBindings, kernel.log());
        MenuVocabulary.registerConditions(menuBindings, kernel.permissions(), kernel.log());
        StringConditions.register(menuBindings, kernel.log());
        ListConditions.register(menuBindings, kernel.log());
        HubTrail hubTrail = guiRegistry.trail();
        menuBindings.condition(
                "from-hub",
                (ctx, args) -> hubTrail.cameFrom(ctx.viewer().getUniqueId(), args.getOrDefault("value", "")));
        menuBindings.action("hub-back", ctx -> hubTrail.back(ctx.viewer()));
        resources.addListener(new HubTrailListener(hubTrail));
        NumericSpatialConditions.register(menuBindings, kernel.log());
        MenuVocabulary.registerPlaceholders(menuBindings);
        InfoPlaceholders.register(menuBindings);
        LiveDataSources.register(menuBindings, kernel.scheduler());
        LuckPermsGroupSource.register(menuBindings, plugin.getServer(), kernel.log());
        Toasts menuToasts = new Toasts(plugin, new PaperScheduler(plugin));
        MessagingActions.register(menuBindings, menuToasts, kernel.playerLookup(), kernel.log());
        CommandActions.register(
                menuBindings, new BukkitClickCommandRunner(), allowMenuConsole, allowMenuOp, kernel.log());
        MovementActions.register(menuBindings, menuServerConnector, kernel.log());
        MenuControlActions.register(menuBindings, kernel.log());
        ListControlActions.register(menuBindings, kernel.log());
        SoundActions.register(menuBindings, kernel.log());
        PapiPlaceholders.registerInto(menuBindings);
        resources.onClose(() -> {
            menuListener.uninstall();
            menus.shutdown();
        });

        AtomicReference<EconomyBackends> menuCurrencyBackends = new AtomicReference<>();
        String defaultCurrency =
                config.scoped(ModuleId.of("custommenus").configRoot()).getString("default-currency", "vault");
        Currencies menuCurrencies = new Currencies(menuCurrencyBackends::get, kernel.log(), defaultCurrency);
        resources.currencies(menuCurrencies);
        EconomyActions.register(menuBindings, menuCurrencies, hooks.capability(PermissionQuery.class), kernel.log());

        CachingPlayerDataStore playerData =
                new CachingPlayerDataStore(PlayerDataRepositories.jooq(persistence), kernel.scheduler());
        resources.playerData(playerData);
        resources.addListener(new PlayerDataLifecycleListener(playerData, kernel.scheduler()));
        PlayerMeta menuPlayerMeta = new PlayerMeta(plugin);
        ItemActions.register(menuBindings, kernel.log());
        DataActions.register(menuBindings, playerData, menuPlayerMeta, kernel.log());
        PlayerDataPlaceholders.register(menuBindings, playerData, menuPlayerMeta);
        RequirementConditions.register(menuBindings, menuCurrencies, menuPlayerMeta, kernel.log());
        ClientProtocol clientProtocol = ViaVersionClientProtocol.bind(plugin.getServer(), kernel.log());
        IntegrationConditions.register(
                menuBindings,
                hooks.capability(PermissionQuery.class),
                menuCurrencies,
                kernel.cooldowns(),
                clientProtocol,
                plugin.getServer(),
                kernel.log());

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
        SharedCacheRefresh cacheRefresh = SharedCacheRefresh.wire(
                NetworkConfig.from(config),
                bus.bus().registry(),
                kernel.scheduler(),
                kernel.log(),
                plugin.getServer().getOnlinePlayers().size());
        resources.addListener(new SharedCacheRefreshListener(cacheRefresh));
        cacheRefresh.start();
        resources.onClose(cacheRefresh::stop);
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
        IntegrationsWiring.Wired integrations =
                IntegrationsWiring.wire(plugin, config, kernel, persistence, resources.worldPhase());
        resources.onClose(integrations.stop());
        resources.addReloadTask(ReloadTask.kernel(
                "map markers", integrations.redrawMarkers(), "warp and spawn markers drawn again on the web map"));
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
        resources.addCommand(new LangCommand(
                wiredKernel.localeStore(),
                wiredKernel.catalog(),
                kernel.messages(),
                kernel.messageSink(),
                wiredKernel.resolver(),
                kernel.playerLookup(),
                kernel.scheduler()));
        resources.addCommand(new BackupCommand(
                new DataDirBackupSnapshot(plugin.getDataFolder().toPath(), "backup", kernel.log()),
                kernel.scheduler(),
                kernel.log(),
                kernel.messages()));
        UxmChatStepBack chat = new UxmChatStepBack(plugin.getServer());
        resources.addCommand(new HelpCommand(
                () -> resources.commands().stream()
                        .filter(command -> !chat.coversCommand(command.commandId()))
                        .toList(),
                kernel.messages()));
        applyCatalog(plugin, kernel, wiredKernel.resolver(), resources);
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.locale.ClientLocaleListener(
                wiredKernel.resolver().clients()));
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.locale.SharedLanguageListener(
                wiredKernel.localeStore()));
        resources.onClose(wiredKernel.localeStore()::flush);
        return resources;
    }

    private static void applyCatalog(
            JavaPlugin plugin, KernelPorts kernel, LocaleResolver resolver, CloseableResources resources) {
        CommandSpecCheck.problems(resources.registered())
                .forEach(problem -> kernel.log().warn("command catalogue: {}", problem));
        List<CommandDefinition> defs = CommandAliasDefaults.augment(resources.registered().stream()
                .map(r -> new CommandDefinition(new CommandId(r.commandId()), r.defaultName(), r.defaultAliases()))
                .toList());
        CommandCatalogConfig.Loaded loaded =
                new CommandCatalogConfig(plugin.getDataFolder().toPath(), kernel.log()).loadAll();
        CommandCatalog.Resolution resolution = CommandCatalog.resolve(
                defs,
                loaded.overrides(),
                loaded.guiDefault(),
                FamilyCommandWords.reservedOn(plugin.getServer().getPluginManager()));
        resolution.warnings().forEach(w -> kernel.log().warn("command catalog: {}", w.message()));
        writeDefaultCatalog(plugin, resolution.effective(), kernel.log());
        Map<String, EffectiveCommand> byId =
                resolution.effective().stream().collect(Collectors.toMap(e -> e.id().value(), e -> e));
        resources.catalogBinding(new CatalogBinding(byId));
        resources.addListener(new LocalizedCommandVisibilityListener(
                resolution.effective(),
                resolver,
                plugin.getPluginMeta().getName().toLowerCase(Locale.ROOT)));
        resources.guiRootBinding(new GuiRootBinding(byId));
    }

    private static void writeDefaultCatalog(
            JavaPlugin plugin,
            List<EffectiveCommand> effective,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path file = dataFolder.resolve("commands.conf");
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

    private static Optional<PlaceholderApiSupport.Registration> registerPlaceholders(
            JavaPlugin plugin,
            PlaceholderContexts placeholders,
            CloseableResources resources,
            com.uxplima.uxmessentials.shared.application.port.Logger log) {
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
        List<HealthCheck> checks = new ArrayList<>();
        checks.add(new DatabaseHealthCheck(persistence));
        checks.add(persistence.integrityCheck(new WorldFolders(plugin.getServer())::exists));
        if (economyEnabled(registry, config)) {
            checks.add(new EconomyProviderHealthCheck(plugin.getServer().getServicesManager(), plugin));
        }
        checks.add(new SoftDependencyHealthCheck(plugin.getServer().getPluginManager(), config));
        checks.add(new CommandConflictHealthCheck(plugin.getServer().getPluginManager()));
        checks.add(new BusTransportHealthCheck(bus.health()));
        bus.peers().ifPresent(peers -> checks.add(new ClusterPeersHealthCheck(peers)));
        bus.duplicateServerNames().ifPresent(duplicates -> checks.add(new ServerNameHealthCheck(duplicates)));
        checks.add(new SchedulerHealthCheck());
        checks.add(new UpdateHealthCheck(UpdateCheckSettings.from(config).enabled()));
        checks.add(new ModuleCountHealthCheck(registry, config));
        checks.add(new MenuFilesHealthCheck(plugin.getDataFolder().toPath().resolve("menus"), () -> {
            Supplier<List<String>> names = resources.menuNames();
            return names == null ? List.of() : names.get();
        }));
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
        links.visibleNetwork = com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.of(
                new com.uxplima.uxmessentials.shared.application.networkpresence.NetworkPlayers(
                        presence, kernel.playerLookup()::nameCase),
                new com.uxplima.uxmessentials.vanish.adapter.outbound.BukkitVanishLevelResolver()::seeLevel);
        com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions.network(links.visibleNetwork);
        resources.onClose(() -> com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions.network(
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.NONE));
        Server server = plugin.getServer();
        presenceTrack.readTraitsWith(player -> presenceTraits(server, links, player));
        if (com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess.isPresent(server)) {
            com.uxplima.uxmessentials.shared.adapter.inbound.networkpresence.LuckPermsPresenceTraits.watch(
                    plugin, kernel.scheduler(), presenceTrack);
        }
        links.presenceTrack = presenceTrack;
        links.firstJoins = new com.uxplima.uxmessentials.shared.application.FirstJoins(
                PlayerNameRepositories.known(persistence), kernel.log());
        resources.addListener(new com.uxplima.uxmessentials.shared.adapter.inbound.lookup.FirstJoinListener(
                links.firstJoins, links.networked, kernel.playerLookup()::isOnline));
        Guis.install(plugin);
        resources.onClose(Guis::uninstall);
        com.uxplima.uxmlib.gui.anvil.AnvilInput anvil = new com.uxplima.uxmlib.gui.anvil.AnvilInput(plugin);
        anvil.install();
        resources.onClose(anvil::uninstall);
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
        menuTextInputRef.set(textInput);
        links.securityEntryInput = new com.uxplima.uxmessentials.security.adapter.SecureEntryInput(
                textInput,
                input.settings(),
                anvil,
                new GuiText(kernel.messages()),
                resolvedBedrock == null ? BedrockDetector.NONE : resolvedBedrock,
                resolvedScreen == null ? BedrockScreen.NONE : resolvedScreen,
                kernel.scheduler(),
                kernel.log());
        links.playerPicker = new com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView(
                menus,
                kernel.scheduler(),
                textInput,
                plugin.getServer(),
                kernel.messages(),
                kernel.messageSink(),
                links.visibleNetwork);
        links.playerPicker.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        GuiLayouts guiLayouts = new GuiLayouts(plugin.getDataFolder().toPath(), kernel.log());
        ClaimProvidersConfig claimProviders = LibraryClaims.read(config, kernel.log());
        IpCapture ipCapture = wireIpHistory(plugin, registry, config, persistence, kernel, resources);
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
        links.placeholders.serverMetrics(new BukkitServerMetrics(plugin.getServer(), Instant.now()));
        links.placeholders.players(kernel.playerLookup());
        links.placeholders.boardWords(
                kernel.messages(),
                line -> net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .stripTags(line));
        links.placeholders.playerFacts(new BukkitPlayerFacts(plugin.getServer(), languages));
        links.placeholders.cooldowns(kernel.cooldowns());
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
        links.placeholders.menu(new MenusMenuPlaceholders(menus));
        links.placeholders.modules(new RegistryModulesPlaceholders(wiredModules));
        resources.onClose(hops::stopArrivals);
        return links.placeholders.build();
    }

    private static void wireBoards(
            JavaPlugin plugin,
            ConfigStore config,
            KernelPorts kernel,
            Persistence persistence,
            CloseableResources resources,
            ContextLinks links) {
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

    private static long cents(com.uxplima.uxmessentials.economy.domain.Money money) {
        return money.amount().movePointRight(2).longValue();
    }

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
        links.queries.register(
                UxmSkinQuery.class,
                new SkinQueries(wired.repository(), ctx.kernel().scheduler()));
        links.placeholders.skin(new RepositorySkinPlaceholders(wired.repository()));
        links.storedSkins = account -> wired.repository().find(account).map(PlayerSkin::texture);
        resources.onClose(() -> links.storedSkins = HeadTextures.StoredSkins.none());
    }

    private static void wireServerTweaks(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        ServerTweaksWiring.Wired wired = ServerTweaksWiring.wire(plugin, ctx);
        wired.listeners().forEach(resources::addListener);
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
        links.queries.register(
                UxmInvRollbackQuery.class,
                new InvRollbackQueries(wired.repository(), ctx.kernel().scheduler()));
        links.actions.register(
                UxmInvRollbackActions.class,
                source -> new InvRollbackActions(wired.restorer(), ctx.kernel().playerLookup()));
        links.placeholders.invrollback(wired.placeholders());
        guiRegistry.register(new ManagementGuiEntry(
                "invrollback",
                com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey.INVROLLBACK_GUI_HUB_TILE,
                Material.RECOVERY_COMPASS,
                EnforcementPermissions.INVROLLBACK_RESTORE,
                PickPlayerTile.opener(
                        Objects.requireNonNull(links.playerPicker, "playerPicker"),
                        com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey.INVROLLBACK_GUI_PICK_TITLE,
                        ctx.kernel().playerLookup(),
                        guiRegistry.trail(),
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
        VillagersWiring.Wired wired = VillagersWiring.wire(
                ctx,
                plugin.getServer(),
                menus,
                menuBindings,
                plugin.getDataFolder().toPath());
        wired.listeners().forEach(resources::addListener);
        wired.commands().forEach(resources::addCommand);
        java.util.function.Consumer<org.bukkit.entity.Player> openManager = wired.openManager();
        if (openManager != null) {
            guiRegistry.register(new ManagementGuiEntry(
                    "villagers",
                    com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey.VILLAGERS_MANAGER_HUB_TILE,
                    Material.VILLAGER_SPAWN_EGG,
                    ContentPermissions.VILLAGERS_MANAGER,
                    (player, viewer) -> openManager.accept(player)));
        }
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
        LockoutBan lockoutBan = links.securityLockoutBan == null
                ? LockoutBan.NONE
                : new ModerationLockoutBan(
                        links.securityLockoutBan,
                        CommandFeedback.refOf(plugin.getServer().getConsoleSender()));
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
        links.placeholders.security(new SessionSecurityPlaceholders(
                wired.sessions(),
                SecurityConfig.from(ctx.config()).joinVerification().enabled()));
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
        CommandControlWiring.Wired wired = CommandControlWiring.wire(plugin.getServer(), ctx);
        wired.listeners().forEach(resources::addListener);
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmCommandControlQuery.class,
                new com.uxplima.uxmessentials.commandcontrol.adapter.outbound.api.CommandControlQueries(
                        wired.state(),
                        wired.groups(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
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
        links.queries.register(UxmTradeQuery.class, new TradeQueries(wired.sessions()));
        links.tradeSessions = wired.sessions();
        guiRegistry.register(new ManagementGuiEntry(
                "trade",
                com.uxplima.uxmessentials.trade.domain.TradeMessageKey.TRADE_HUB_TILE,
                Material.BUNDLE,
                com.uxplima.uxmessentials.trade.adapter.inbound.command.TradeCommand.PERMISSION,
                PickPlayerTile.opener(
                        Objects.requireNonNull(links.playerPicker, "playerPicker"),
                        com.uxplima.uxmessentials.trade.domain.TradeMessageKey.TRADE_PICK_TITLE,
                        ctx.kernel().playerLookup(),
                        guiRegistry.trail(),
                        (player, viewer, target) -> wired.request().accept(player, target.name()))));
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
        var provider = links.economyProvider;
        var currency = links.economyCurrency;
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
        resources.addListener(wired.cacheListener());
        wired.cacheListener().loadOnline(plugin.getServer().getOnlinePlayers());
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
        resources.onClose(wired.stop());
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
        var provider = links.economyProvider;
        var currency = links.economyCurrency;
        Optional<SurvivalSales> sales = provider != null && currency != null
                ? Optional.of(new ProviderSurvivalSales(provider, currency))
                : Optional.empty();
        SurvivalWiring.Wired wired =
                SurvivalWiring.wire(ctx, sales, guiLayouts, guiRegistry, menus, plugin.getServer());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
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
        resources.addReloadTask(wired.reloadTask(ctx.moduleId()));
        resources.menuNames(wired.menuNames());
    }

    private static void wireCustomCommands(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, Menus menus, TextInput textInput) {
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
        LinkedTeleportFee fee = new LinkedTeleportFee(
                () -> links.economyProvider,
                () -> links.economyCurrency,
                ctx.kernel().scheduler(),
                ctx.kernel().log(),
                receipts(ctx));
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
        links.staffTeleport = new com.uxplima.uxmessentials.staff.adapter.StaffWiring.TeleportSeam(
                wired.services().engine(), wired.services().crossServerStaff());
        links.jailGate = wired.jailGate();
        links.requestVisibility = wired.requestVisibility();
        links.homeRespawnLocator = wired.homeRespawnLocator();
        links.warpRespawnLocator = wired.warpRespawnLocator();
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
        TeleportEngine engine = Objects.requireNonNull(
                links.teleportEngine,
                "worlds /worlds tp and /worlds spawn delegate teleport execution but the teleport engine is unavailable");
        WorldEntryFee entryFee = new LinkedWorldEntryFee(() -> links.economyProvider, () -> links.economyCurrency);
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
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
                links.network.enabled(),
                links.presence,
                plugin.getDataFolder().toPath());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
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
        resources.worldPhase().run("worlds claim and reconcile", wired.startReconcile());
        resources.onClose(wired.stop());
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
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "homes",
                com.uxplima.uxmessentials.homes.domain.HomesMessageKey.HOME_MENU_TITLE,
                Material.RED_BED,
                DestinationPermissions.HOME_USE,
                (player, viewer) -> wired.listView().open(player)));
    }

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
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "economy",
                com.uxplima.uxmessentials.economy.domain.EconomyMessageKey.WALLET_GUI_TITLE,
                Material.GOLD_INGOT,
                EconomyPermissions.ECONOMY_WALLET,
                (player, viewer) -> wired.walletView().open(player, wired.defaultCurrency())));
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
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "warps",
                com.uxplima.uxmessentials.warps.domain.WarpsMessageKey.WARP_MENU_TITLE,
                Material.LODESTONE,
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
                guiRegistry.trail(),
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
        links.staffOpenContainer = wired.services().openContainer();
        links.offlineStorage = wired.offlineStorage();
        resources.onClose(() -> links.offlineStorage =
                com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage.unavailable());
        links.playtimeAfkStatus = wired.afkStatus();
        registerPlayerstateTiles(ctx, links, guiRegistry, wired);
    }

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
                        guiRegistry.trail(),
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
                        guiRegistry.trail(),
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
        GuiText guiText = new GuiText(ctx.kernel().messages());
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
                menuBindings,
                guiRegistry.trail());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        links.mutePolicy = wired.mutePolicy();
        links.afkStatus = wired.afkStatus();
        com.uxplima.uxmessentials.messaging.application.port.IgnoreStore ignoreLists =
                wired.stores().ignores();
        links.requestIgnores.bind((owner, other) -> ignoreLists
                .load(owner)
                .blocks(other, com.uxplima.uxmessentials.messaging.domain.IgnoreChannel.REQUEST));
        MessagingActions.bindWhispers((from, target, text) -> wired.privateMessages()
                .send(
                        com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(from),
                        target,
                        com.uxplima.uxmessentials.messaging.domain.MessageBody.of(text.replace('§', ' '))));
        resources.onClose(MessagingActions::unbindWhispers);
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
        links.staffAudience = new com.uxplima.uxmessentials.messaging.adapter.outbound.BukkitStaffAudience();
    }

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
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            wired.mutePolicy().joined(com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs.toRef(online));
        }
        resources.onClose(wired::stop);
        resources.worldPhase().run("jail server claim", wired.jailServerAdoption());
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
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "moderation",
                com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey.MOD_GUI_LIST_TITLE,
                org.bukkit.Material.IRON_BARS,
                EnforcementPermissions.MODERATION_GUI,
                (player, viewer) -> wired.guiViews().open(player, viewer)));
        links.staffModerationFreeze = new com.uxplima.uxmessentials.staff.adapter.StaffWiring.ModerationFreezeSeam(
                wired.freeze(), wired.sanctions());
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
        resources.onClose(wired.shulkerView()::flushAll);
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "itemworld",
                com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey.GUI_HUB_TITLE,
                Material.CRAFTING_TABLE,
                ItemworldPermissions.ITEMWORLD_GUI,
                (player, viewer) -> wired.hubView().open(player)));
        links.queries.register(
                com.uxplima.uxmessentials.api.query.UxmItemworldQuery.class,
                new com.uxplima.uxmessentials.itemworld.adapter.outbound.api.ItemworldQueries(
                        wired.powertools(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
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
        links.placeholders.communication(new StoreCommunicationPlaceholders(
                wired.chatLock(), wired.optOutStore(), ChatMetaSources.affixes(plugin.getServer()), HudText::lineFor));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "announcer schedule and info pages re-read from disk"));
        resources.onClose(wired::stop);
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "communication",
                com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey.GUI_PANEL_TITLE,
                Material.BELL,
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
        LeaderboardProviders leaderboards = new LeaderboardProviders(
                links.balanceLeaderboard == null ? Map.of() : Map.of("balance", links.balanceLeaderboard));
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
        resources.addReloadTask(ReloadTask.kernel(
                "hologram words", wired.renderer()::redrawAll, "every hologram drawn again in the new words"));
        links.placeholders.holograms(new RepositoryHologramsPlaceholders(wired.repository()));
        resources.onClose(links.importTargets.holograms(wired.cache(), wired.view()));
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "holograms",
                com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey.HOLOGRAM_GUI_LIST_TITLE,
                org.bukkit.Material.NAME_TAG,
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
        ScoreboardWiring.Wired wired = ScoreboardWiring.wire(plugin, ctx, guiLayouts, menus, guiRegistry.trail());
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        links.placeholders.scoreboard(new StoreScoreboardPlaceholders(wired.visibility(), wired.renderer()));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "boards and animations re-read; online sidebars refreshed"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
        guiRegistry.register(new com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry(
                "scoreboard",
                com.uxplima.uxmessentials.scoreboard.domain.ScoreboardMessageKey.GUI_TITLE,
                Material.PAINTING,
                ContentPermissions.SCOREBOARD_GUI,
                (player, viewer) -> wired.settingsView().open(player, viewer)));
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
        com.uxplima.uxmessentials.bossbar.adapter.BossBarWiring.Wired wired =
                com.uxplima.uxmessentials.bossbar.adapter.BossBarWiring.wire(plugin, ctx);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "bars and animations re-read; online boss bars redrawn"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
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
        TablistWiring.Wired wired = TablistWiring.wire(plugin, ctx);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmTablistActions.class,
                source -> new com.uxplima.uxmessentials.tablist.adapter.outbound.api.TablistActions(
                        wired.renderer(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
        links.placeholders.tablist(new RendererTablistPlaceholders(wired.renderer()));
        resources.addReloadTask(ReloadTask.forModule(
                ctx.moduleId(), wired.reload(), "formats, layout rows and animations re-read; online tabs refreshed"));
        wired.startBackgroundWork();
        resources.onClose(wired::stop);
    }

    private static void wireNametags(
            JavaPlugin plugin, ModuleContext ctx, CloseableResources resources, ContextLinks links) {
        com.uxplima.uxmessentials.vanish.application.port.VanishStore vanishStore = links.vanishStore;
        com.uxplima.uxmessentials.nametags.application.port.NametagVanish vanish = vanishStore == null
                ? com.uxplima.uxmessentials.nametags.application.port.NametagVanish.ALWAYS_VISIBLE
                : new com.uxplima.uxmessentials.nametags.adapter.outbound.AuthorityNametagVanish(
                        vanishStore, java.util.Objects.requireNonNull(links.vanishLevelResolver));
        NametagsWiring.Wired wired = NametagsWiring.wire(plugin, ctx, vanish, links.teams);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        links.actions.register(
                com.uxplima.uxmessentials.api.action.UxmNametagActions.class,
                source -> new com.uxplima.uxmessentials.nametags.adapter.outbound.api.NametagActions(
                        wired.presenter(),
                        ctx.kernel().playerLookup(),
                        ctx.kernel().scheduler()));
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
        StaffWiring.StaffSeams seams = new StaffWiring.StaffSeams(
                Optional.ofNullable(links.staffVanishSeam),
                Optional.ofNullable(links.staffOpenContainer),
                Optional.ofNullable(links.staffAudience),
                Optional.ofNullable(links.staffModerationFreeze),
                Optional.ofNullable(links.staffTeleport));
        InProcessDomainEventPublisher events =
                (InProcessDomainEventPublisher) ctx.kernel().events();
        StaffWiring.Wired wired = StaffWiring.wire(
                plugin, ctx, persistence, bus, seams, events, guiRegistry, menus, menuBindings, links.visibleNetwork);
        wired.commands().forEach(resources::addCommand);
        wired.listeners().forEach(resources::addListener);
        links.placeholders.staff(
                new StaffStaffPlaceholders(wired.services().store(), plugin.getServer(), links.visibleNetwork));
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

    private static final class ContextLinks {
        private volatile com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage offlineStorage =
                com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage.unavailable();
        private volatile HeadTextures.StoredSkins storedSkins = HeadTextures.StoredSkins.none();
        private java.util.function.Supplier<java.util.Set<String>> livePeers = java.util.Set::of;
        private java.util.function.BooleanSupplier proxyAnswering = () -> false;
        private boolean networked;
        private @Nullable CachingPlayerNameIndex nameIndex;
        private com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork visibleNetwork =
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork.NONE;
        private com.uxplima.uxmessentials.shared.application.networkpresence.@org.jspecify.annotations.Nullable TrackNetworkPresence
                presenceTrack;
        private com.uxplima.uxmessentials.shared.application.@org.jspecify.annotations.Nullable FirstJoins firstJoins;
        private com.uxplima.uxmessentials.shared.adapter.inbound.gui.@org.jspecify.annotations.Nullable PlayerPickerView
                playerPicker;
        private @org.jspecify.annotations.Nullable TeleportEngine teleportEngine;
        private com.uxplima.uxmessentials.economy.application.port.@org.jspecify.annotations.Nullable EconomyProvider
                economyProvider;
        private com.uxplima.uxmessentials.economy.domain.@org.jspecify.annotations.Nullable Currency economyCurrency;
        private com.uxplima.uxmessentials.economy.domain.@org.jspecify.annotations.Nullable CurrencyRegistry
                economyCurrencies;
        private com.uxplima.uxmessentials.economy.application.port.@org.jspecify.annotations.Nullable CurrencyBackendRegistry
                economyBackends;
        private boolean economyAllowsNonAtomicRecurring;
        private @org.jspecify.annotations.Nullable WarpEconomy warpEconomy;
        private @org.jspecify.annotations.Nullable KitEconomy kitEconomy;
        private Optional<com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims> networkClaims =
                Optional.empty();
        private Optional<com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger> dailyRewards =
                Optional.empty();
        private com.uxplima.uxmessentials.shared.application.port.@org.jspecify.annotations.Nullable PlayerClaimLedger
                claimLedger;
        private com.uxplima.uxmessentials.kits.application.port.@org.jspecify.annotations.Nullable PendingKitResets
                kitResets;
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
        private final com.uxplima.uxmessentials.shared.adapter.outbound.MutableRequestIgnores requestIgnores =
                new com.uxplima.uxmessentials.shared.adapter.outbound.MutableRequestIgnores();
        private final com.uxplima.uxmessentials.shared.adapter.outbound.MutableHiddenPlayers hiddenPlayers =
                new com.uxplima.uxmessentials.shared.adapter.outbound.MutableHiddenPlayers();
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
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable VanishStore
                vanishStore;
        private com.uxplima.uxmessentials.vanish.application.@org.jspecify.annotations.Nullable ToggleVanish
                vanishToggle;
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable VanishLevelResolver
                vanishLevelResolver;
        private com.uxplima.uxmessentials.vanish.application.port.@org.jspecify.annotations.Nullable NetworkVanishStore
                vanishNetwork;
        private @org.jspecify.annotations.Nullable TradeSessions tradeSessions;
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
        private final PlaceholderContexts.Builder placeholders = PlaceholderContexts.builder();
        private final com.uxplima.uxmessentials.shared.adapter.outbound.board.EssentialsBoards boards =
                new com.uxplima.uxmessentials.shared.adapter.outbound.board.EssentialsBoards();
        private final com.uxplima.uxmessentials.shared.adapter.outbound.api.QueryContexts queries;
        private final com.uxplima.uxmessentials.shared.adapter.outbound.api.ActionContexts actions;
        private final AuditChannel auditChannel;
        private final NetworkPresence presence;
        private final CrossServerHops hops;
        private final ImportTargets importTargets;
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

        private final PlayerTeamCoordinator teams = new PlayerTeamCoordinator();
    }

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

    @FunctionalInterface
    interface ModuleLoader {
        void load(FeatureModule module);
    }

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
        long startedAt = System.nanoTime();
        module.start(ctx);
        long loadMillis = (System.nanoTime() - startedAt) / 1_000_000L;
        resources.onClose(module::stop);
        log.info("module " + module.id() + " loaded in " + loadMillis + " ms");
    }
}
