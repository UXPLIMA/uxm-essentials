package com.uxplima.uxmessentials.npc.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import org.jspecify.annotations.Nullable;

public record NpcRescoped(NpcName name, @Nullable ServerScope scope) implements NpcEvent {

    public NpcRescoped {
        Objects.requireNonNull(name, "name");
    }
}
