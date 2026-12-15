package com.uxplima.uxmessentials.npc.application;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.npc.domain.Npc;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class ListNpcs {

    private final NpcRepository repository;
    private final Notifier notifier;

    public ListNpcs(NpcRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public List<Npc> list(PlayerRef viewer) {
        return list(viewer, null);
    }

    public List<Npc> list(PlayerRef viewer, @Nullable String typeFilter) {
        Objects.requireNonNull(viewer, "viewer");
        List<Npc> matched = select(typeFilter);
        if (matched.isEmpty()) {
            notifier.send(viewer, NpcMessageKey.NPC_LIST_EMPTY);
            return matched;
        }
        notifier.send(viewer, NpcMessageKey.NPC_LIST_HEADER, Map.of("count", Integer.toString(matched.size())));
        for (Npc npc : matched) {
            notifier.send(
                    viewer,
                    NpcMessageKey.NPC_LIST_ENTRY,
                    Map.of(
                            "name",
                            npc.name().value(),
                            "world",
                            npc.location().world().name()));
        }
        return matched;
    }

    private List<Npc> select(@Nullable String typeFilter) {
        List<Npc> all = repository.all();
        if (typeFilter == null) {
            return all;
        }
        String upper = typeFilter.strip().toUpperCase(Locale.ROOT);
        return all.stream()
                .filter(npc -> npc.entityType().equals(upper))
                .sorted(Comparator.comparing(npc -> npc.name().value()))
                .toList();
    }
}
