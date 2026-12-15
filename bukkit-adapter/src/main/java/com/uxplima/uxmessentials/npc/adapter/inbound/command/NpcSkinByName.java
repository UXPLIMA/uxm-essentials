package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import com.uxplima.uxmessentials.npc.application.SetNpcSkin;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.application.port.SkinService;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NpcSkinByName {

    private final SkinService skinService;
    private final SetNpcSkin setSkin;
    private final NpcRepository repository;
    private final Notifier notifier;
    private final Scheduler scheduler;

    public NpcSkinByName(
            SkinService skinService,
            SetNpcSkin setSkin,
            NpcRepository repository,
            Notifier notifier,
            Scheduler scheduler) {
        this.skinService = Objects.requireNonNull(skinService, "skinService");
        this.setSkin = Objects.requireNonNull(setSkin, "setSkin");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public boolean apply(PlayerRef actor, NpcName name, String username) {
        Objects.requireNonNull(username, "username");
        return resolveAndApply(
                actor,
                name,
                username,
                NpcMessageKey.NPC_SKIN_FETCHING,
                NpcMessageKey.NPC_SKIN_FETCH_FAILED,
                skinService::fetchByName);
    }

    public boolean applyFromUrl(PlayerRef actor, NpcName name, String imageUrl) {
        Objects.requireNonNull(imageUrl, "imageUrl");
        return resolveAndApply(
                actor,
                name,
                imageUrl,
                NpcMessageKey.NPC_SKIN_FETCHING_URL,
                NpcMessageKey.NPC_SKIN_GENERATE_FAILED,
                skinService::fetchFromUrl);
    }

    private boolean resolveAndApply(
            PlayerRef actor,
            NpcName name,
            String source,
            MessageKey working,
            MessageKey failed,
            Function<String, CompletableFuture<Optional<NpcSkin>>> fetch) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        if (!repository.exists(name)) {
            notifier.send(actor, NpcMessageKey.NPC_NOT_FOUND, Map.of("name", name.value()));
            return false;
        }
        notifier.send(actor, working, Map.of("player", source));
        var unused = fetch.apply(source).thenAccept(skin -> onResolved(actor, name, source, failed, skin));
        return true;
    }

    private void onResolved(PlayerRef actor, NpcName name, String source, MessageKey failed, Optional<NpcSkin> skin) {
        scheduler.onGlobal(() -> {
            if (skin.isPresent()) {
                setSkin.setSkin(actor, name, skin.get());
            } else {
                notifier.send(actor, failed, Map.of("player", source));
            }
        });
    }
}
