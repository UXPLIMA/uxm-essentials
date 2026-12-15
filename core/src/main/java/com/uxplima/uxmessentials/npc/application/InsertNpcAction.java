package com.uxplima.uxmessentials.npc.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcError;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;

public final class InsertNpcAction {

    private final NpcRepository repository;
    private final Notifier notifier;

    public InsertNpcAction(NpcRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, NpcError> insert(
            PlayerRef actor, NpcName name, int index1Based, boolean after, ClickAction action) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(action, "action");
        Optional<Npc> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, NpcError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(NpcError.NOT_FOUND);
        }
        Npc npc = existing.get();
        int size = npc.actions().size();
        if (index1Based < 1 || index1Based > size) {
            notifier.send(
                    actor,
                    NpcError.ACTION_INDEX_INVALID.messageKey(),
                    Map.of("name", name.value(), "index", Integer.toString(index1Based)));
            return Result.err(NpcError.ACTION_INDEX_INVALID);
        }
        int position = after ? index1Based : index1Based - 1;
        repository.save(npc.withActionInsertedAt(position, action));
        notifier.send(
                actor,
                NpcMessageKey.NPC_ACTION_INSERTED,
                Map.of("name", name.value(), "index", Integer.toString(position + 1)));
        return Result.ok();
    }
}
