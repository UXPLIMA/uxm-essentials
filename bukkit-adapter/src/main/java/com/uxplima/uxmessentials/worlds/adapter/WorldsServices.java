package com.uxplima.uxmessentials.worlds.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldMainOpener;
import com.uxplima.uxmessentials.worlds.application.BackupWorld;
import com.uxplima.uxmessentials.worlds.application.ClaimWorld;
import com.uxplima.uxmessentials.worlds.application.CreateWorld;
import com.uxplima.uxmessentials.worlds.application.DeleteWorld;
import com.uxplima.uxmessentials.worlds.application.ImportWorld;
import com.uxplima.uxmessentials.worlds.application.ListBackups;
import com.uxplima.uxmessentials.worlds.application.ListWorlds;
import com.uxplima.uxmessentials.worlds.application.LoadWorld;
import com.uxplima.uxmessentials.worlds.application.PregenWorld;
import com.uxplima.uxmessentials.worlds.application.RestoreWorld;
import com.uxplima.uxmessentials.worlds.application.SetGamerule;
import com.uxplima.uxmessentials.worlds.application.SetWorldAlias;
import com.uxplima.uxmessentials.worlds.application.SetWorldProperty;
import com.uxplima.uxmessentials.worlds.application.SetWorldServer;
import com.uxplima.uxmessentials.worlds.application.SetWorldSpawn;
import com.uxplima.uxmessentials.worlds.application.UnloadWorld;
import com.uxplima.uxmessentials.worlds.application.UnregisterWorld;
import com.uxplima.uxmessentials.worlds.application.WorldInfo;
import com.uxplima.uxmessentials.worlds.application.WorldTeleportService;
import com.uxplima.uxmessentials.worlds.application.port.GameRuleCatalog;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldsServices {

    private final CreateWorld createWorld;
    private final ImportWorld importWorld;
    private final LoadWorld loadWorld;
    private final UnloadWorld unloadWorld;
    private final UnregisterWorld unregisterWorld;
    private final DeleteWorld deleteWorld;
    private final ListWorlds listWorlds;
    private final WorldInfo worldInfo;
    private final SetWorldProperty setWorldProperty;
    private final SetGamerule setGamerule;
    private final SetWorldSpawn setWorldSpawn;
    private final SetWorldAlias setWorldAlias;
    private final PregenWorld pregen;
    private final WorldTeleportService worldTeleport;
    private final BackupWorld backupWorld;
    private final ListBackups listBackups;
    private final RestoreWorld restoreWorld;
    private final GameRuleCatalog gameRuleCatalog;
    private final WorldRepository repository;
    private final Scheduler scheduler;
    private final Supplier<Set<WorldName>> onDiskScanner;
    private final UnaryOperator<String> worldNames;
    private final BiConsumer<Player, PlayerRef> openWorldList;
    private final WorldMainOpener openWorldMain;
    private final ClaimWorld claimWorld;
    private final SetWorldServer setWorldServer;
    private final String localScope;
    private final boolean showRemote;
    private final AtomicReference<List<String>> importable = new AtomicReference<>(List.of());

    public WorldsServices(
            CreateWorld createWorld,
            ImportWorld importWorld,
            LoadWorld loadWorld,
            UnloadWorld unloadWorld,
            UnregisterWorld unregisterWorld,
            DeleteWorld deleteWorld,
            ListWorlds listWorlds,
            WorldInfo worldInfo,
            SetWorldProperty setWorldProperty,
            SetGamerule setGamerule,
            SetWorldSpawn setWorldSpawn,
            SetWorldAlias setWorldAlias,
            PregenWorld pregen,
            GameRuleCatalog gameRuleCatalog,
            WorldRepository repository,
            Scheduler scheduler,
            Supplier<Set<WorldName>> onDiskScanner,
            UnaryOperator<String> worldNames,
            WorldTeleportService worldTeleport,
            BackupWorld backupWorld,
            ListBackups listBackups,
            RestoreWorld restoreWorld,
            BiConsumer<Player, PlayerRef> openWorldList,
            WorldMainOpener openWorldMain,
            ClaimWorld claimWorld,
            SetWorldServer setWorldServer,
            String localScope,
            boolean showRemote) {
        this.createWorld = Objects.requireNonNull(createWorld, "createWorld");
        this.importWorld = Objects.requireNonNull(importWorld, "importWorld");
        this.loadWorld = Objects.requireNonNull(loadWorld, "loadWorld");
        this.unloadWorld = Objects.requireNonNull(unloadWorld, "unloadWorld");
        this.unregisterWorld = Objects.requireNonNull(unregisterWorld, "unregisterWorld");
        this.deleteWorld = Objects.requireNonNull(deleteWorld, "deleteWorld");
        this.listWorlds = Objects.requireNonNull(listWorlds, "listWorlds");
        this.worldInfo = Objects.requireNonNull(worldInfo, "worldInfo");
        this.setWorldProperty = Objects.requireNonNull(setWorldProperty, "setWorldProperty");
        this.setGamerule = Objects.requireNonNull(setGamerule, "setGamerule");
        this.setWorldSpawn = Objects.requireNonNull(setWorldSpawn, "setWorldSpawn");
        this.setWorldAlias = Objects.requireNonNull(setWorldAlias, "setWorldAlias");
        this.pregen = Objects.requireNonNull(pregen, "pregen");
        this.gameRuleCatalog = Objects.requireNonNull(gameRuleCatalog, "gameRuleCatalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.onDiskScanner = Objects.requireNonNull(onDiskScanner, "onDiskScanner");
        this.worldNames = Objects.requireNonNull(worldNames, "worldNames");
        this.worldTeleport = Objects.requireNonNull(worldTeleport, "worldTeleport");
        this.backupWorld = Objects.requireNonNull(backupWorld, "backupWorld");
        this.listBackups = Objects.requireNonNull(listBackups, "listBackups");
        this.restoreWorld = Objects.requireNonNull(restoreWorld, "restoreWorld");
        this.openWorldList = Objects.requireNonNull(openWorldList, "openWorldList");
        this.openWorldMain = Objects.requireNonNull(openWorldMain, "openWorldMain");
        this.claimWorld = Objects.requireNonNull(claimWorld, "claimWorld");
        this.setWorldServer = Objects.requireNonNull(setWorldServer, "setWorldServer");
        this.localScope = Objects.requireNonNull(localScope, "localScope");
        this.showRemote = showRemote;
    }

    public SetWorldServer setWorldServer() {
        return setWorldServer;
    }

    public boolean showRemote() {
        return showRemote;
    }

    public ClaimWorld claimWorld() {
        return claimWorld;
    }

    public String localScope() {
        return localScope;
    }

    public CreateWorld createWorld() {
        return createWorld;
    }

    public ImportWorld importWorld() {
        return importWorld;
    }

    public LoadWorld loadWorld() {
        return loadWorld;
    }

    public UnloadWorld unloadWorld() {
        return unloadWorld;
    }

    public UnregisterWorld unregisterWorld() {
        return unregisterWorld;
    }

    public DeleteWorld deleteWorld() {
        return deleteWorld;
    }

    public ListWorlds listWorlds() {
        return listWorlds;
    }

    public WorldInfo worldInfo() {
        return worldInfo;
    }

    public SetWorldProperty setWorldProperty() {
        return setWorldProperty;
    }

    public SetGamerule setGamerule() {
        return setGamerule;
    }

    public SetWorldSpawn setWorldSpawn() {
        return setWorldSpawn;
    }

    public SetWorldAlias setWorldAlias() {
        return setWorldAlias;
    }

    public PregenWorld pregen() {
        return pregen;
    }

    public WorldTeleportService worldTeleport() {
        return worldTeleport;
    }

    public BackupWorld backupWorld() {
        return backupWorld;
    }

    public ListBackups listBackups() {
        return listBackups;
    }

    public RestoreWorld restoreWorld() {
        return restoreWorld;
    }

    public void openWorldList(Player player, PlayerRef viewer) {
        openWorldList.accept(player, viewer);
    }

    public void openWorldMain(Player player, PlayerRef viewer, WorldName world) {
        openWorldMain.open(player, viewer, world);
    }

    public List<String> gameRuleNames() {
        return gameRuleCatalog.names();
    }

    public WorldRepository repository() {
        return repository;
    }

    public Scheduler scheduler() {
        return scheduler;
    }

    public String worldNameOf(String raw) {
        return worldNames.apply(raw);
    }

    public List<String> importableFolders() {
        return Objects.requireNonNull(importable.get());
    }

    public void refreshImportableFolders() {
        scheduler.async(() -> {
            Set<WorldName> registered =
                    repository.all().stream().map(ManagedWorld::name).collect(Collectors.toSet());
            List<String> candidates = onDiskScanner.get().stream()
                    .filter(name -> !registered.contains(name))
                    .map(WorldName::value)
                    .sorted()
                    .toList();
            importable.set(candidates);
        });
    }
}
