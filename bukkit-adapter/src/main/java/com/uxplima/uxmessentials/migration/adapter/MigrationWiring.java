package com.uxplima.uxmessentials.migration.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.economy.adapter.EconomyConfig;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.kits.adapter.outbound.ConfigurateKitRepository;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.messaging.adapter.MessagingSettings;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.migration.AccountNames;
import com.uxplima.uxmessentials.migration.BackupSnapshot;
import com.uxplima.uxmessentials.migration.BlacklistedWorldSkip;
import com.uxplima.uxmessentials.migration.ImportData;
import com.uxplima.uxmessentials.migration.ImportMode;
import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.MigrationAudit;
import com.uxplima.uxmessentials.migration.PlayerWarpRecordWriter;
import com.uxplima.uxmessentials.migration.RecordWriter;
import com.uxplima.uxmessentials.migration.UserRecordWriter;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.SourceRegistry;
import com.uxplima.uxmessentials.migration.convert.athelion.AthelionPlayerWarpsConvert;
import com.uxplima.uxmessentials.migration.convert.ax.AxPlayerWarpsConfig;
import com.uxplima.uxmessentials.migration.convert.ax.AxPlayerWarpsConvert;
import com.uxplima.uxmessentials.migration.convert.decentholograms.DecentHologramsConvert;
import com.uxplima.uxmessentials.migration.convert.essentialsx.EssentialsXConvert;
import com.uxplima.uxmessentials.migration.convert.essentialsx.map.WorldNameResolver;
import com.uxplima.uxmessentials.migration.convert.fancyholograms.FancyHologramsConvert;
import com.uxplima.uxmessentials.migration.convert.litebans.LiteBansConfig;
import com.uxplima.uxmessentials.migration.convert.litebans.LiteBansConvert;
import com.uxplima.uxmessentials.migration.convert.live.LiveBalanceConvert;
import com.uxplima.uxmessentials.migration.convert.multiverse.MultiverseConvert;
import com.uxplima.uxmessentials.migration.convert.olzie.OlziePlayerWarpsConfig;
import com.uxplima.uxmessentials.migration.convert.olzie.OlziePlayerWarpsConvert;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.persistence.economy.WalletRepositories;
import com.uxplima.uxmessentials.persistence.holograms.HologramRepositories;
import com.uxplima.uxmessentials.persistence.homes.HomeRepositories;
import com.uxplima.uxmessentials.persistence.ledger.ClaimLedgers;
import com.uxplima.uxmessentials.persistence.lookup.JooqPlayerNameRepository;
import com.uxplima.uxmessentials.persistence.messaging.MessagingStores;
import com.uxplima.uxmessentials.persistence.moderation.ModerationStores;
import com.uxplima.uxmessentials.persistence.playerwarps.PlayerWarpRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.warps.WarpRepositories;
import com.uxplima.uxmessentials.persistence.worlds.WorldRepositories;
import com.uxplima.uxmessentials.playerwarps.adapter.PlayerwarpsWiring;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.AuditChannel;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.BukkitOfflineProfiles;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.warps.adapter.WarpsWiring;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MigrationWiring {

    private static final String DEFAULT_SOURCE_PATH = "Essentials";

    private MigrationWiring() {}

    public static MigrationImportService wire(
            Plugin plugin,
            Persistence persistence,
            ConfigStore migrationConfig,
            ConfigStore economyConfig,
            ConfigStore warpsConfig,
            ConfigStore playerwarpsConfig,
            Scheduler scheduler,
            Logger log,
            AuditChannel auditChannel,
            boolean enabled,
            Optional<ConfigStore> messagingConfig,
            ImportTargets targets,
            BusPublisher publisher,
            String worldScope) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(migrationConfig, "migrationConfig");
        Objects.requireNonNull(economyConfig, "economyConfig");
        Objects.requireNonNull(warpsConfig, "warpsConfig");
        Objects.requireNonNull(playerwarpsConfig, "playerwarpsConfig");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(publisher, "publisher");
        Objects.requireNonNull(worldScope, "worldScope");
        SourceRegistry registry = sourceRegistry(plugin, persistence, migrationConfig, economyConfig, log);
        ImportData importData = new ImportData(audit(auditChannel), backup(plugin, log), log);
        Writers writers = writers(
                targets,
                new DatabaseStores(plugin, persistence, economyConfig, log, worldScope),
                ports(persistence, economyConfig, warpsConfig, playerwarpsConfig, log, messagingConfig),
                publisher,
                scheduler);
        ImportOptions options = options(plugin, migrationConfig, log);
        return new MigrationImportService(
                registry, importData, writers.live(), writers.dryRun(), options, scheduler, log, enabled);
    }

    private static SourceRegistry sourceRegistry(
            Plugin plugin,
            Persistence persistence,
            ConfigStore migrationConfig,
            ConfigStore economyConfig,
            Logger log) {
        WorldNameResolver worlds = new BukkitWorldNameResolver(plugin.getServer());
        Currency defaultCurrency = new EconomyConfig(economyConfig).currencies().defaultCurrency();
        JooqPlayerNameRepository names = new JooqPlayerNameRepository(persistence.dsl());
        FeedAccounts accounts = new FeedAccounts(plugin.getServer(), () -> names.loadRecent(Integer.MAX_VALUE));
        List<Convert> built = new ArrayList<>();
        built.add(new EssentialsXConvert(worlds, log));
        built.add(new LiveBalanceConvert(
                SourceId.of("vault"),
                "Vault",
                "the live Vault economy provider",
                new VaultBalanceFeed(plugin, defaultCurrency, accounts)));
        built.add(new LiveBalanceConvert(
                SourceId.of("playerpoints"),
                "PlayerPoints",
                "the live PlayerPoints plugin",
                new PlayerPointsBalanceFeed(plugin, accounts, log)));
        built.add(new LiteBansConvert(liteBansConfig(plugin, migrationConfig), log));
        built.add(new DecentHologramsConvert(worlds, decentHologramsDirectory(plugin)));
        built.add(new FancyHologramsConvert(worlds, fancyHologramsFile(plugin)));
        built.add(new AxPlayerWarpsConvert(axPlayerWarpsConfig(plugin, migrationConfig), worlds, log));
        built.add(new AthelionPlayerWarpsConvert(worlds, athelionDataFile(plugin, migrationConfig), log));
        built.add(new OlziePlayerWarpsConvert(olziePlayerWarpsConfig(plugin, migrationConfig), worlds, log));
        built.add(new MultiverseConvert(multiverseWorldsFile(plugin), Clock.systemUTC(), log));
        return new SourceRegistry(built);
    }

    private static OlziePlayerWarpsConfig olziePlayerWarpsConfig(Plugin plugin, ConfigStore migrationConfig) {
        ConfigStore olzie = migrationConfig.scoped("olzieplayerwarps");
        String jdbcUrl = olzie.getString("jdbc-url", "");
        String username = olzie.getString("username", "");
        String password = olzie.getString("password", "");
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        return new OlziePlayerWarpsConfig(Optional.of(jdbcUrl), username, password, Optional.ofNullable(pluginsDir));
    }

    private static AxPlayerWarpsConfig axPlayerWarpsConfig(Plugin plugin, ConfigStore migrationConfig) {
        ConfigStore ax = migrationConfig.scoped("axplayerwarps");
        String jdbcUrl = ax.getString("jdbc-url", "");
        String username = ax.getString("username", "");
        String password = ax.getString("password", "");
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        return new AxPlayerWarpsConfig(Optional.of(jdbcUrl), username, password, Optional.ofNullable(pluginsDir));
    }

    private static Path athelionDataFile(Plugin plugin, ConfigStore migrationConfig) {
        String configured =
                migrationConfig.scoped("athelionplayerwarps").getString("data-file", "PlayerWarps/data.yml");
        return pluginsDirectory(plugin).resolve(configured);
    }

    private static Path decentHologramsDirectory(Plugin plugin) {
        return pluginsDirectory(plugin).resolve("DecentHolograms").resolve("holograms");
    }

    private static Path multiverseWorldsFile(Plugin plugin) {
        return pluginsDirectory(plugin).resolve("Multiverse-Core").resolve("worlds.yml");
    }

    private static Path fancyHologramsFile(Plugin plugin) {
        return pluginsDirectory(plugin).resolve("FancyHolograms").resolve("holograms.yml");
    }

    private static Path pluginsDirectory(Plugin plugin) {
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        return pluginsDir != null ? pluginsDir : Path.of("plugins");
    }

    private static LiteBansConfig liteBansConfig(Plugin plugin, ConfigStore migrationConfig) {
        ConfigStore litebans = migrationConfig.scoped("litebans");
        String jdbcUrl = litebans.getString("jdbc-url", "");
        String username = litebans.getString("username", "");
        String password = litebans.getString("password", "");
        String tablePrefix = litebans.getString("table-prefix", "litebans_");
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        return new LiteBansConfig(
                Optional.of(jdbcUrl), username, password, tablePrefix, Optional.ofNullable(pluginsDir));
    }

    static Writers writers(
            ImportTargets targets,
            FallbackStores stores,
            WriterPorts ports,
            BusPublisher publisher,
            Scheduler scheduler) {
        HomeRepository homes = targets.homesOr(stores::homes);
        WalletRepository wallets = targets.walletsOr(stores::wallets);
        WarpRepository warps = targets.warpsOr(stores::warps);
        KitRepository kits = targets.kitsOr(stores::kits);
        HologramRepository holograms = targets.hologramsOr(stores::holograms);
        WorldRepository worldRegistry = targets.worldsOr(stores::worlds);
        PlayerWarpRecordWriter playerWarps = ports.playerWarps().apply(targets.playerWarpsOr(stores::playerWarps));
        UserRecordWriter users = new UserRecordWriter(
                homes,
                wallets,
                ports.mail(),
                new LedgerKitClaimTarget(ports.kitClaims(), targets.kitClaims()),
                ports.mailRetention(),
                StyledText::escape,
                ports.defaultCurrency(),
                ports.clock());
        RecordWriter repositories = new RepositoryRecordWriter(
                users,
                warps,
                ports.moderation(),
                kits,
                holograms,
                worldRegistry,
                playerWarps,
                ports.accounts(),
                ports.clock(),
                ports.log());
        RecordWriter dryRun = new DryRunRecordWriter(
                users,
                warps,
                ports.moderation(),
                kits,
                holograms,
                worldRegistry,
                playerWarps,
                ports.accounts(),
                ports.clock());
        return new Writers(
                new AnnouncingRecordWriter(
                        heldToWorldBlacklists(repositories, ports), publisher, scheduler, targets::mutesImported),
                heldToWorldBlacklists(dryRun, ports));
    }

    private static RecordWriter heldToWorldBlacklists(RecordWriter writer, WriterPorts ports) {
        return new BlacklistedWorldSkip(writer, ports.warpWorlds(), ports.playerWarpWorlds());
    }

    private static WriterPorts ports(
            Persistence persistence,
            ConfigStore economyConfig,
            ConfigStore warpsConfig,
            ConfigStore playerwarpsConfig,
            Logger log,
            Optional<ConfigStore> messagingConfig) {
        Clock clock = Clock.systemUTC();
        Optional<MailRepository> mail = messagingConfig.map(ignored -> MessagingStores.mail(persistence));
        Duration mailRetention = messagingConfig
                .map(config -> new MessagingSettings(config).mailRetention())
                .orElse(Duration.ZERO);
        return new WriterPorts(
                ModerationStores.repository(persistence),
                repository -> playerWarpWriter(repository, persistence, clock, log),
                mail,
                mailRetention,
                ClaimLedgers.claims(persistence),
                new EconomyConfig(economyConfig).currencies().defaultCurrency(),
                () -> WarpsWiring.worldBlacklist(warpsConfig),
                () -> PlayerwarpsWiring.worldBlacklist(playerwarpsConfig),
                new IndexAccountNames(new JooqPlayerNameRepository(persistence.dsl()), System::nanoTime),
                clock,
                log);
    }

    private static PlayerWarpRecordWriter playerWarpWriter(
            PlayerWarpRepository repository, Persistence persistence, Clock clock, Logger log) {
        BukkitOfflineProfiles profiles = new BukkitOfflineProfiles();
        return new PlayerWarpRecordWriter(
                repository,
                PlayerWarpRepositories.passwordStore(persistence),
                PlayerWarpRepositories.memberStore(persistence, log),
                PlayerWarpRepositories.whitelistStore(persistence, clock),
                PlayerWarpRepositories.banStore(persistence),
                PlayerWarpRepositories.favouriteStore(persistence, clock),
                PlayerWarpRepositories.ratingStore(persistence),
                uuid -> profiles.byUuid(uuid).map(PlayerRef::name));
    }

    private static KitRepository kitRepository(Plugin plugin, Logger log) {
        Path dataFolder = plugin.getDataFolder().toPath();
        Path kitsDir = dataFolder.resolve("modules").resolve("kits").resolve("kits");
        Path legacy = dataFolder.resolve("kits.conf");
        return ConfigurateKitRepository.load(kitsDir, legacy, log);
    }

    private static MigrationAudit audit(AuditChannel auditChannel) {
        return new AuditChannelMigrationAudit(auditChannel.logger());
    }

    private static BackupSnapshot backup(Plugin plugin, Logger log) {
        return new DataDirBackupSnapshot(plugin.getDataFolder().toPath(), log);
    }

    private static ImportOptions options(Plugin plugin, ConfigStore config, Logger log) {
        Path pluginsDir = plugin.getDataFolder().toPath().getParent();
        String configured = config.getString("source-path", DEFAULT_SOURCE_PATH);
        Path sourcePath = pluginsDir == null ? Path.of(configured) : pluginsDir.resolve(configured);
        ImportPolicies policies = ImportPolicies.read(config, log);
        return new ImportOptions(sourcePath, ImportMode.LIVE, policies.onConflict(), policies.balancePolicy());
    }

    interface FallbackStores {

        HomeRepository homes();

        WalletRepository wallets();

        WarpRepository warps();

        KitRepository kits();

        HologramRepository holograms();

        WorldRepository worlds();

        PlayerWarpRepository playerWarps();
    }

    private static final class DatabaseStores implements FallbackStores {

        private final Plugin plugin;
        private final Persistence persistence;
        private final ConfigStore economyConfig;
        private final Logger log;
        private final String server;

        DatabaseStores(Plugin plugin, Persistence persistence, ConfigStore economyConfig, Logger log, String server) {
            this.plugin = plugin;
            this.server = server;
            this.persistence = persistence;
            this.economyConfig = economyConfig;
            this.log = log;
        }

        @Override
        public HomeRepository homes() {
            return HomeRepositories.cached(persistence);
        }

        @Override
        public WalletRepository wallets() {
            CurrencyRegistry currencies = new EconomyConfig(economyConfig).currencies();
            return WalletRepositories.repository(persistence, currencies, Clock.systemUTC());
        }

        @Override
        public WarpRepository warps() {
            return WarpRepositories.cached(persistence);
        }

        @Override
        public KitRepository kits() {
            return kitRepository(plugin, log);
        }

        @Override
        public HologramRepository holograms() {
            return HologramRepositories.cached(persistence);
        }

        @Override
        public WorldRepository worlds() {
            return WorldRepositories.cached(persistence, server);
        }

        @Override
        public PlayerWarpRepository playerWarps() {
            return PlayerWarpRepositories.cached(persistence);
        }
    }

    record WriterPorts(
            ModerationRepository moderation,
            Function<PlayerWarpRepository, PlayerWarpRecordWriter> playerWarps,
            Optional<MailRepository> mail,
            Duration mailRetention,
            PlayerClaimLedger kitClaims,
            Currency defaultCurrency,
            Supplier<WorldBlacklist> warpWorlds,
            Supplier<WorldBlacklist> playerWarpWorlds,
            AccountNames accounts,
            Clock clock,
            Logger log) {}

    record Writers(AnnouncingRecordWriter live, RecordWriter dryRun) {}
}
