package com.uxplima.uxmessentials.worlds.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.worlds.domain.WorldName;

record WorldHopTarget(WorldName world, boolean staff) {

    private static final String STAFF_PREFIX = "staff:";

    WorldHopTarget {
        Objects.requireNonNull(world, "world");
    }

    String encode() {
        return staff ? STAFF_PREFIX + world.value() : world.value();
    }

    static Optional<WorldHopTarget> decode(String ref) {
        Objects.requireNonNull(ref, "ref");
        boolean staff = ref.startsWith(STAFF_PREFIX);
        String name = staff ? ref.substring(STAFF_PREFIX.length()) : ref;
        try {
            return Optional.of(new WorldHopTarget(WorldName.of(name), staff));
        } catch (IllegalArgumentException unreadable) {
            return Optional.empty();
        }
    }
}
