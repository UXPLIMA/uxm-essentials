package com.uxplima.uxmessentials.worlds.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.worlds.application.port.WorldArchive;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.BackupId;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;

public final class BackupWorld {

    private final WorldRepository repository;
    private final WorldArchive archive;
    private final Notifier notifier;
    private final Scheduler scheduler;

    public BackupWorld(WorldRepository repository, WorldArchive archive, Notifier notifier, Scheduler scheduler) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.archive = Objects.requireNonNull(archive, "archive");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public Result<BackupId, WorldError> backup(PlayerRef who, WorldName world) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(world, "world");
        if (!repository.exists(world)) {
            notify(who, WorldsMessageKey.WORLD_NOT_FOUND, Map.of("world", world.value()));
            return Result.err(WorldError.NOT_FOUND);
        }
        notify(who, WorldsMessageKey.WORLD_BACKUP_STARTED, Map.of("world", world.value()));
        return archive.backup(who, world);
    }

    private void notify(PlayerRef who, MessageKey key, Map<String, String> placeholders) {
        scheduler.onEntity(who, () -> notifier.send(who, key, placeholders));
    }
}
