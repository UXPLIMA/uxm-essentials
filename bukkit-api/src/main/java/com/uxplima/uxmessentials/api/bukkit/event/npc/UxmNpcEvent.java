package com.uxplima.uxmessentials.api.bukkit.event.npc;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class UxmNpcEvent extends UxmEvent {

    private final String npcName;
    private final @Nullable UUID actorId;
    private final @Nullable String actorName;

    protected UxmNpcEvent(String npcName, @Nullable UUID actorId, @Nullable String actorName) {
        this.npcName = Objects.requireNonNull(npcName, "npcName");
        this.actorId = actorId;
        this.actorName = actorName;
    }

    public String getNpcName() {
        return npcName;
    }

    public @Nullable UUID getActorId() {
        return actorId;
    }

    public @Nullable String getActorName() {
        return actorName;
    }

    public @Nullable Player getActor() {
        return actorId == null ? null : Bukkit.getPlayer(actorId);
    }
}
