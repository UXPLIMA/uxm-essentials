package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.holograms.application.port.LinkedNpcLocator;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.event.NpcCreated;
import com.uxplima.uxmessentials.npc.domain.event.NpcDeleted;
import com.uxplima.uxmessentials.npc.domain.event.NpcMoved;
import com.uxplima.uxmessentials.npc.domain.event.NpcRescoped;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class EventDrivenNpcLocator implements LinkedNpcLocator, Consumer<DomainEvent> {

    private record Known(Position at, @Nullable ServerScope scope) {}

    private final Map<String, Known> known = new ConcurrentHashMap<>();
    private final LocalServer local;
    private final Consumer<String> reanchor;
    private final Consumer<String> rescoped;

    public EventDrivenNpcLocator(
            NpcRepository repository, LocalServer local, Consumer<String> reanchor, Consumer<String> rescoped) {
        Objects.requireNonNull(repository, "repository");
        this.local = Objects.requireNonNull(local, "local");
        this.reanchor = Objects.requireNonNull(reanchor, "reanchor");
        this.rescoped = Objects.requireNonNull(rescoped, "rescoped");
        for (Npc npc : repository.all()) {
            known.put(npc.name().value(), new Known(npc.location(), npc.scope()));
        }
    }

    @Override
    public boolean shownHere(String npcName) {
        Objects.requireNonNull(npcName, "npcName");
        return shown(known.get(npcName));
    }

    @Override
    public Optional<Position> locate(String npcName) {
        Objects.requireNonNull(npcName, "npcName");
        return Optional.ofNullable(known.get(npcName)).map(Known::at);
    }

    public void refresh(String npcName, Optional<Npc> fresh) {
        Objects.requireNonNull(npcName, "npcName");
        Objects.requireNonNull(fresh, "fresh");
        update(npcName, fresh.map(npc -> new Known(npc.location(), npc.scope())).orElse(null));
    }

    @Override
    public void accept(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        if (event instanceof NpcCreated created) {
            update(created.name().value(), new Known(created.location(), null));
        } else if (event instanceof NpcRescoped changed) {
            Known before = known.get(changed.name().value());
            if (before != null) {
                update(changed.name().value(), new Known(before.at(), changed.scope()));
            }
        } else if (event instanceof NpcMoved moved) {
            Known before = known.get(moved.name().value());
            update(moved.name().value(), new Known(moved.to(), before == null ? null : before.scope()));
        } else if (event instanceof NpcDeleted deleted) {
            update(deleted.name().value(), null);
        }
    }

    private void update(String name, @Nullable Known after) {
        Known before = after == null ? known.remove(name) : known.put(name, after);
        if (shown(before) != shown(after)) {
            rescoped.accept(name);
        } else if (before != null && (after == null || !before.at().equals(after.at()))) {
            reanchor.accept(name);
        }
    }

    private boolean shown(@Nullable Known npc) {
        return npc == null || local.covers(npc.scope());
    }
}
