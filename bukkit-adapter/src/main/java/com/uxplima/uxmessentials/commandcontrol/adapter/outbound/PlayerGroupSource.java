package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface PlayerGroupSource {

    Optional<String> groupOf(UUID who);

    static PlayerGroupSource empty() {
        return who -> Optional.empty();
    }
}
