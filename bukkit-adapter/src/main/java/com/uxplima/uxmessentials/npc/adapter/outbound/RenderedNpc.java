package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.npc.domain.Npc;

record RenderedNpc(Npc npc, int entityId) {

    private static final String PROFILE_SEED_PREFIX = "uxmnpc:";

    RenderedNpc {
        Objects.requireNonNull(npc, "npc");
    }

    RenderedNpc withNpc(Npc updated) {
        return new RenderedNpc(updated, entityId);
    }

    UUID profileId() {
        return profileIdFor(npc.name().value());
    }

    static UUID profileIdFor(String name) {
        return UUID.nameUUIDFromBytes((PROFILE_SEED_PREFIX + name).getBytes(StandardCharsets.UTF_8));
    }
}
