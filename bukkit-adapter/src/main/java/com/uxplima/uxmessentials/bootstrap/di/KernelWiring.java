package com.uxplima.uxmessentials.bootstrap.di;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.outbound.OwningThreadReads;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.BukkitDomainGate;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.EventBridges;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.VetoRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.config.ConfigurateConfigStore;
import com.uxplima.uxmessentials.shared.adapter.outbound.cooldown.PdcCooldowns;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.log.Slf4jLogger;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.BukkitOfflineProfiles;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.BukkitPlayerLocator;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.BukkitWorldLookup;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.CachingPlayerNameIndex;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.IndexedPlayerLookup;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.NameCaseStateFile;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlinePlayerIndex;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.ServerNameCase;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.AdventureTranslations;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.CatalogMessages;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.HoconLocaleCatalog;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.LocaleResolver;
import com.uxplima.uxmessentials.shared.adapter.outbound.message.SharedLocaleStore;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.BukkitPermissions;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsAccess;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.LuckPermsMetaSource;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.MetaSource;
import com.uxplima.uxmessentials.shared.adapter.outbound.scheduler.FoliaScheduler;
import com.uxplima.uxmessentials.shared.adapter.outbound.sink.BukkitMessageSink;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HttpClientFetcher;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.MojangSkins;
import com.uxplima.uxmessentials.shared.adapter.outbound.warmup.SchedulerWarmups;
import com.uxplima.uxmessentials.shared.application.LiveNameCase;
import com.uxplima.uxmessentials.shared.application.ledger.NetworkClaims;
import com.uxplima.uxmessentials.shared.application.ledger.NetworkCooldowns;
import com.uxplima.uxmessentials.shared.application.message.CatalogLines;
import com.uxplima.uxmessentials.shared.application.message.MessageKeyCatalog;
import com.uxplima.uxmessentials.shared.application.module.FeatureModule;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.MigrationSet;
import com.uxplima.uxmessentials.shared.application.module.ModuleRegistry;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.LocaleCatalog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import com.uxplima.uxmlib.text.language.SharedLanguage;
import com.uxplima.uxmlib.text.style.Theme;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class KernelWiring {

    private static final MessageKey PREFIX_KEY = () -> "prefix";

    private static final String DEFAULT_LOCALE_PATH = "messages.default-locale";

    private static final String LANGUAGE_DEFAULT_PATH = "language.default";

    private static final String SHIPPED_DEFAULT = "en";

    private static final String LANGUAGE_FOLLOW_CLIENT_PATH = "language.follow-client";

    private static final String LANGUAGE_FORCE_PATH = "language.force";

    private static final String SKIN_LOOKUP_PATH = "skins.mojang-lookup";
    private static final String NAME_CASE_PATH = "lookup.name-case";

    private KernelWiring() {}

    record Kernel(
            KernelPorts ports,
            SharedLocaleStore localeStore,
            LocaleCatalog catalog,
            LocaleResolver resolver,
            java.util.Locale serverDefault,
            CachingPlayerNameIndex nameIndex,
            Optional<NetworkClaims> networkClaims,
            OnlinePlayerIndex online,
            LiveNameCase nameCase) {
        Kernel {
            Objects.requireNonNull(ports, "ports");
            Objects.requireNonNull(localeStore, "localeStore");
            Objects.requireNonNull(catalog, "catalog");
            Objects.requireNonNull(resolver, "resolver");
            Objects.requireNonNull(serverDefault, "serverDefault");
            Objects.requireNonNull(nameIndex, "nameIndex");
            Objects.requireNonNull(networkClaims, "networkClaims");
            Objects.requireNonNull(online, "online");
            Objects.requireNonNull(nameCase, "nameCase");
        }
    }

    static ConfigStore loadConfig(Plugin plugin, Logger log) {
        Path dataFolder = plugin.getDataFolder().toPath();
        return ConfigurateConfigStore.loadLayout(dataFolder, log);
    }

    static Logger logger(Plugin plugin) {
        return new Slf4jLogger(plugin.getSLF4JLogger());
    }

    static Persistence openPersistence(Plugin plugin, ConfigStore config, Logger log, ModuleRegistry registry) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(registry, "registry");
        Path dataFolder = plugin.getDataFolder().toPath();
        return Persistence.open(config, dataFolder, migrationLocations(config, registry), log);
    }

    private static List<String> migrationLocations(ConfigStore config, ModuleRegistry registry) {
        List<String> locations = new ArrayList<>();
        locations.add("db/migration");
        for (FeatureModule module : registry.enabledModules(config)) {
            for (MigrationSet migration : module.migrations()) {
                if (!locations.contains(migration.location())) {
                    locations.add(migration.location());
                }
            }
        }
        return locations;
    }

    static Kernel wire(
            Plugin plugin,
            ConfigStore config,
            Logger log,
            Supplier<Theme> theme,
            Optional<PlayerClaimLedger> sharedLedger) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(sharedLedger, "sharedLedger");

        Scheduler scheduler = new FoliaScheduler(plugin);
        OwningThreadReads reads = OwningThreadReads.onServer(scheduler, plugin, log);
        Permissions permissions = new BukkitPermissions(metaSource(log), reads);
        Clock clock = Clock.systemUTC();
        Optional<NetworkClaims> networkClaims =
                sharedLedger.map(ledger -> new NetworkClaims(ledger, scheduler, clock, log));
        Cooldowns cooldowns = networkClaims
                .<Cooldowns>map(claims -> new NetworkCooldowns(claims, permissions, clock))
                .orElseGet(() -> new PdcCooldowns(plugin, permissions, clock, reads));
        Path messagesDir = plugin.getDataFolder().toPath().resolve("messages");
        LocaleCatalog catalog = new HoconLocaleCatalog(log, messagesDir, theme);
        String prefix = catalog.template(java.util.Locale.ENGLISH, PREFIX_KEY);

        SharedLocaleStore localeStore = new SharedLocaleStore(
                SharedLanguage.onServer(),
                new org.bukkit.NamespacedKey(plugin, "lang-override"),
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf")),
                scheduler::async);
        LanguageSettings language = languageSettings(config, log);
        java.util.Locale serverDefault = language.defaultLocale();
        LocaleResolver resolver = new LocaleResolver(
                localeStore,
                new com.uxplima.uxmessentials.shared.adapter.outbound.message.ClientLocales(),
                language,
                catalog::covers);
        new AdventureTranslations(catalog, log).register(MessageKeyCatalog.all());

        CachingPlayerNameIndex nameIndex = new CachingPlayerNameIndex(scheduler, log);
        OnlinePlayerIndex online = new OnlinePlayerIndex();
        LiveNameCase nameCase = new LiveNameCase(
                LiveNameCase.Setting.parse(config.getString(NAME_CASE_PATH, "auto"), log),
                ServerNameCase.of(plugin.getServer()),
                plugin.getServer().getOnlineMode(),
                new NameCaseStateFile(plugin.getDataFolder().toPath(), scheduler, log),
                log);

        VetoRegistry vetoes = new VetoRegistry();
        EventBridges.installAllVetoes(vetoes);

        MojangSkins mojangSkins =
                new MojangSkins(scheduler, log, new HttpClientFetcher(log), config.getBoolean(SKIN_LOOKUP_PATH, true));

        CatalogMessages messages = new CatalogMessages(catalog, resolver);
        HudText.useCatalogLines(new CatalogLines(messages, catalog::declares));
        HudText.useLanguages(
                viewer -> resolver.resolve(new com.uxplima.uxmessentials.shared.domain.PlayerRef(viewer, "")));

        KernelPorts ports = new KernelPorts(
                scheduler,
                permissions,
                cooldowns,
                new SchedulerWarmups(scheduler, permissions),
                messages,
                new BukkitMessageSink(scheduler, prefix, messageBridgeFactory()),
                new IndexedPlayerLookup(
                        new BukkitOfflineProfiles(), nameIndex, online, nameCase, Bukkit::isPrimaryThread),
                new BukkitWorldLookup(),
                new BukkitPlayerLocator(),
                new InProcessDomainEventPublisher(log),
                log,
                mojangSkins,
                new BukkitDomainGate(vetoes, plugin.getServer().getPluginManager(), log));
        return new Kernel(
                ports, localeStore, catalog, resolver, serverDefault, nameIndex, networkClaims, online, nameCase);
    }

    static LanguageSettings languageSettings(ConfigStore config, Logger log) {
        String legacy = config.getString(DEFAULT_LOCALE_PATH, "").strip();
        String written = config.getString(LANGUAGE_DEFAULT_PATH, "").strip();
        boolean shipped = written.isEmpty() || written.equalsIgnoreCase(SHIPPED_DEFAULT);
        if (!legacy.isEmpty() && !shipped && !legacy.equalsIgnoreCase(written)) {
            log.warn(
                    "config.conf names a default language twice: language.default = {} is read, and the old"
                            + " messages.default-locale = {} is not. Remove the old line.",
                    written,
                    legacy);
        }
        String tag = shipped && !legacy.isEmpty() ? legacy : written.isEmpty() ? SHIPPED_DEFAULT : written;
        boolean followClient = config.getBoolean(LANGUAGE_FOLLOW_CLIENT_PATH, true);
        String forcedTag = config.getString(LANGUAGE_FORCE_PATH, "").strip();
        java.util.Locale forced = forcedTag.isEmpty() ? null : java.util.Locale.forLanguageTag(forcedTag);
        boolean forcesOne = forced != null && !forced.getLanguage().isEmpty();
        return new LanguageSettings(parsedOr(tag), followClient, forcesOne ? forced : null);
    }

    private static java.util.Locale parsedOr(String tag) {
        java.util.Locale parsed = java.util.Locale.forLanguageTag(tag.strip());
        return parsed.getLanguage().isEmpty() ? java.util.Locale.ENGLISH : parsed;
    }

    private static java.util.function.Function<java.util.UUID, java.util.function.UnaryOperator<String>>
            messageBridgeFactory() {
        if (!PlaceholderApiSupport.isPresent()) {
            return BukkitMessageSink.NO_PRE_PARSE;
        }
        return PlaceholderApiSupport::markupBridge;
    }

    private static MetaSource metaSource(Logger log) {
        if (!LuckPermsAccess.isPresent(Bukkit.getServer())) {
            return MetaSource.none();
        }
        LuckPerms luckPerms = LuckPermsProvider.get();
        return new LuckPermsMetaSource(luckPerms, log);
    }
}
