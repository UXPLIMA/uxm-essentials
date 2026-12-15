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
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.Nullable;

public final class SetNpcRange {

    public enum Kind {
        VIEW,
        TURN
    }

    private final NpcRepository repository;
    private final NpcView view;
    private final Notifier notifier;

    public SetNpcRange(NpcRepository repository, NpcView view, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.view = Objects.requireNonNull(view, "view");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, NpcError> setRange(PlayerRef actor, NpcName name, Kind kind, @Nullable Double blocks) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        Optional<Npc> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, NpcError.NOT_FOUND.messageKey(), Map.of("name", name.value()));
            return Result.err(NpcError.NOT_FOUND);
        }
        Npc base = existing.get();
        Npc updated = kind == Kind.VIEW ? base.withViewDistance(blocks) : base.withTurnDistance(blocks);
        repository.save(updated);
        view.render(updated);
        feedback(actor, name, kind, blocks);
        return Result.ok();
    }

    private void feedback(PlayerRef actor, NpcName name, Kind kind, @Nullable Double blocks) {
        boolean view = kind == Kind.VIEW;
        if (blocks == null) {
            notifier.send(
                    actor,
                    view ? NpcMessageKey.NPC_VIEW_DISTANCE_DEFAULT : NpcMessageKey.NPC_TURN_DISTANCE_DEFAULT,
                    Map.of("name", name.value()));
        } else {
            notifier.send(
                    actor,
                    view ? NpcMessageKey.NPC_VIEW_DISTANCE_SET : NpcMessageKey.NPC_TURN_DISTANCE_SET,
                    Map.of("name", name.value(), "blocks", Double.toString(blocks)));
        }
    }
}
