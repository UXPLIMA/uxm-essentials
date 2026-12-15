package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class StoredSlots {

    public static final int NO_VERSION = -1;

    private final int dataVersion;
    private final Map<Integer, TagPayload> slots;

    public StoredSlots(int dataVersion, Map<Integer, TagPayload> slots) {
        this.dataVersion = dataVersion;
        this.slots = Map.copyOf(Objects.requireNonNull(slots, "slots"));
    }

    public int dataVersion() {
        return dataVersion;
    }

    public @Nullable TagPayload slot(int slot) {
        return slots.get(slot);
    }

    public Map<Integer, TagPayload> filled() {
        return slots;
    }
}
