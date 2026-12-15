package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record CommandWindow(List<Long> timestamps) {

    public CommandWindow {
        Objects.requireNonNull(timestamps, "timestamps");
        timestamps = List.copyOf(timestamps);
    }

    public static CommandWindow empty() {
        return new CommandWindow(List.of());
    }

    public CommandWindow record(long nowMillis, long windowMillis) {
        long cutoff = nowMillis - windowMillis;
        List<Long> kept = new ArrayList<>(timestamps.size() + 1);
        for (long stamp : timestamps) {
            if (stamp > cutoff) {
                kept.add(stamp);
            }
        }
        kept.add(nowMillis);
        return new CommandWindow(kept);
    }

    public int size() {
        return timestamps.size();
    }
}
