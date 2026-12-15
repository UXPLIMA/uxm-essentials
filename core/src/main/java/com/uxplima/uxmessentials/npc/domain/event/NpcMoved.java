package com.uxplima.uxmessentials.npc.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.domain.Position;

public record NpcMoved(NpcName name, Position to) implements NpcEvent {

    public NpcMoved {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(to, "to");
    }
}
