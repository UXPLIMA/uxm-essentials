package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.worlds.application.WorldTeleportService;
import com.uxplima.uxmessentials.worlds.application.WorldsSettings;
import com.uxplima.uxmessentials.worlds.application.port.WorldArchive;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.BackupId;
import com.uxplima.uxmessentials.worlds.domain.BackupRef;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWorldArchive implements WorldArchive {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private static final int RESTORE_EVACUATE_MAX_TICKS = 60;

    private final Server server;
    private final Scheduler scheduler;
    private final WorldEngine engine;
    private final WorldRepository repository;
    private final WorldArchiver archiver;
    private final WorldTeleportService teleporter;
    private final ForcedWorldEntryMarker marker;
    private final WorldsSettings settings;
    private final Notifier notifier;
    private final Logger log;
    private final Path dataFolder;

    public BukkitWorldArchive(
            Server server,
            Scheduler scheduler,
            WorldEngine engine,
            WorldRepository repository,
            WorldArchiver archiver,
            WorldTeleportService teleporter,
            ForcedWorldEntryMarker marker,
            WorldsSettings settings,
            Notifier notifier,
            Logger log,
            Path dataFolder) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.archiver = Objects.requireNonNull(archiver, "archiver");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.marker = Objects.requireNonNull(marker, "marker");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.log = Objects.requireNonNull(log, "log");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
    }

    @Override
    public Result<BackupId, WorldError> backup(PlayerRef initiator, WorldName world) {
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(world, "world");
        BackupId id = new BackupId(STAMP.format(Instant.now()));
        Path folder = worldFolder(world);
        scheduler.async(() -> doBackup(initiator, world, id, folder));
        return Result.ok(id);
    }

    private void doBackup(PlayerRef initiator, WorldName world, BackupId id, Path folder) {
        try {
            archiver.zip(folder, archiveFile(world, id));
            prune(world);
            notify(
                    initiator,
                    WorldsMessageKey.WORLD_BACKUP_CREATED,
                    Map.of("world", world.value(), "backup", id.value()));
        } catch (IOException ioFailure) {
            log.error("backup of " + world.value() + " failed", ioFailure);
            notify(initiator, WorldsMessageKey.WORLD_BACKUP_FAILED, Map.of("world", world.value()));
        }
    }

    @Override
    public List<BackupRef> list(WorldName world) {
        Objects.requireNonNull(world, "world");
        Path dir = backupsDir(world);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (var stream = Files.list(dir)) {
            return stream.filter(p -> p.getFileName().toString().endsWith(".zip"))
                    .map(this::toRef)
                    .flatMap(Optional::stream)
                    .sorted(Comparator.comparing(BackupRef::createdAt).reversed())
                    .toList();
        } catch (IOException ioFailure) {
            log.error("listing backups of " + world.value() + " failed", ioFailure);
            return List.of();
        }
    }

    private Optional<BackupRef> toRef(Path archive) {
        String fileName = archive.getFileName().toString();
        String stem = fileName.substring(0, fileName.length() - ".zip".length());
        try {
            BackupId id = new BackupId(stem);
            Instant createdAt = Files.getLastModifiedTime(archive).toInstant();
            return Optional.of(new BackupRef(id, createdAt, Files.size(archive)));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        } catch (IOException ioFailure) {
            log.error("reading backup metadata of " + archive + " failed", ioFailure);
            return Optional.empty();
        }
    }

    private void prune(WorldName world) {
        List<BackupRef> all = list(world);
        int keep = settings.backupRetentionCount();
        if (all.size() <= keep) {
            return;
        }
        for (BackupRef ref : all.subList(keep, all.size())) {
            try {
                Files.deleteIfExists(archiveFile(world, ref.id()));
            } catch (IOException ioFailure) {
                log.error("pruning backup " + ref.id().value() + " of " + world.value() + " failed", ioFailure);
            }
        }
    }

    @Override
    public Result<Unit, WorldError> restore(PlayerRef initiator, WorldName world, BackupId id) {
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(id, "id");
        Path archive = archiveFile(world, id);
        if (!Files.isRegularFile(archive)) {
            notify(initiator, WorldsMessageKey.WORLD_BACKUP_NOT_FOUND, Map.of("backup", id.value()));
            return Result.err(WorldError.BACKUP_NOT_FOUND);
        }
        Optional<ManagedWorld> managed = repository.find(world);
        if (managed.isEmpty()) {
            notify(initiator, WorldsMessageKey.WORLD_NOT_FOUND, Map.of("world", world.value()));
            return Result.err(WorldError.NOT_FOUND);
        }
        World w = server.getWorld(world.value());
        if (w != null) {
            evacuate(initiator, w);
        }
        ManagedWorld spec = managed.get();
        AtomicReference<AutoCloseable> handle = new AtomicReference<>();
        AtomicInteger attempts = new AtomicInteger();
        handle.set(scheduler.repeatGlobal(
                () -> drainTick(initiator, world, id, archive, spec, handle, attempts),
                Duration.ZERO,
                Duration.ofMillis(50)));
        return Result.ok();
    }

    private void evacuate(PlayerRef initiator, World w) {
        engine.defaultWorldName().ifPresent(def -> {
            for (Player p : List.copyOf(w.getPlayers())) {
                marker.mark(p.getUniqueId());
                teleporter.forcedHere(initiator, BukkitRefs.toRef(p), def);
            }
        });
    }

    private void drainTick(
            PlayerRef initiator,
            WorldName world,
            BackupId id,
            Path archive,
            ManagedWorld managed,
            AtomicReference<AutoCloseable> handle,
            AtomicInteger attempts) {
        World live = server.getWorld(world.value());
        if (live == null) {
            closeHandle(handle);
            handOffSwap(initiator, world, id, archive, managed);
            return;
        }
        if (live.getPlayers().isEmpty()) {
            Result<Unit, WorldError> unloaded = engine.unload(world, false);
            closeHandle(handle);
            if (unloaded.isErr()) {
                notify(initiator, WorldsMessageKey.WORLD_RESTORE_FAILED, Map.of("world", world.value()));
                return;
            }
            handOffSwap(initiator, world, id, archive, managed);
            return;
        }
        if (attempts.incrementAndGet() >= RESTORE_EVACUATE_MAX_TICKS) {
            closeHandle(handle);
            log.warn("restore of {} aborted: players did not leave in time", world.value());
            notify(initiator, WorldsMessageKey.WORLD_RESTORE_FAILED, Map.of("world", world.value()));
        }
    }

    private void closeHandle(AtomicReference<AutoCloseable> handle) {
        AutoCloseable h = handle.getAndSet(null);
        if (h != null) {
            try {
                h.close();
            } catch (Exception failure) {
                log.error("failed to stop restore drain", failure);
            }
        }
    }

    private void handOffSwap(PlayerRef initiator, WorldName world, BackupId id, Path archive, ManagedWorld managed) {
        Path folder = worldFolder(world);
        scheduler.async(() -> swapAndReload(initiator, world, id, archive, managed, folder));
    }

    private void swapAndReload(
            PlayerRef initiator, WorldName world, BackupId id, Path archive, ManagedWorld managed, Path folder) {
        try {
            archiver.deleteTree(folder);
            archiver.unzip(archive, folder);
            scheduler.onGlobal(() -> finishRestore(initiator, world, id, managed));
        } catch (IOException ioFailure) {
            log.error("restore of " + world.value() + " failed", ioFailure);
            notify(initiator, WorldsMessageKey.WORLD_RESTORE_FAILED, Map.of("world", world.value()));
        }
    }

    private void finishRestore(PlayerRef initiator, WorldName world, BackupId id, ManagedWorld managed) {
        engine.load(managed);
        notify(initiator, WorldsMessageKey.WORLD_RESTORED, Map.of("world", world.value(), "backup", id.value()));
    }

    private void notify(PlayerRef ref, MessageKey key, Map<String, String> placeholders) {
        scheduler.onEntity(ref, () -> notifier.send(ref, key, placeholders));
    }

    private Path worldFolder(WorldName name) {
        return new WorldFolders(server).of(name.value());
    }

    private Path backupsDir(WorldName name) {
        return dataFolder.resolve(settings.backupDirectory()).resolve(name.value());
    }

    private Path archiveFile(WorldName world, BackupId id) {
        return backupsDir(world).resolve(id.value() + ".zip");
    }
}
