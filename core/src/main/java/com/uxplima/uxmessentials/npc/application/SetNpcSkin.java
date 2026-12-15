package com.uxplima.uxmessentials.npc.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.application.port.NpcView;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcError;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SetNpcSkin {

    private final NpcRepository repository;
    private final NpcView view;
    private final Notifier notifier;

    public SetNpcSkin(NpcRepository repository, NpcView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, NpcError> setSkin(PlayerRef actor, NpcName name, NpcSkin skin) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(skin, "skin");
        Optional<Npc> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, NpcError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(NpcError.NOT_FOUND);
        }
        if (!existing.get().isPlayerType()) {
            notifier.send(actor, NpcError.SKIN_ONLY_PLAYER.messageKey(), Map.of("name", name.value()));
            return Result.err(NpcError.SKIN_ONLY_PLAYER);
        }
        Npc reskinned = existing.get().withSkin(skin);
        repository.save(reskinned);
        view.render(reskinned);
        notifier.send(actor, NpcMessageKey.NPC_SKIN_SET, Map.of("name", name.value()));
        return Result.ok();
    }

    public Result<Unit, NpcError> clearSkin(PlayerRef actor, NpcName name) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<Npc> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, NpcError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(NpcError.NOT_FOUND);
        }
        Npc cleared = existing.get().withSkin(null);
        repository.save(cleared);
        view.render(cleared);
        notifier.send(actor, NpcMessageKey.NPC_SKIN_CLEARED, Map.of("name", name.value()));
        return Result.ok();
    }
}
