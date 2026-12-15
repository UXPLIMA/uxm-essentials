package com.uxplima.uxmessentials.api.bukkit.event.playerstate;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class UxmPlayerStateEvent extends UxmPlayerEvent {

    private final UUID actorId;
    private final String actorName;
    private final Instant at;

    protected UxmPlayerStateEvent(UUID subjectId, String subjectName, UUID actorId, String actorName, Instant at) {
        super(subjectId, subjectName);
        this.actorId = Objects.requireNonNull(actorId, "actorId");
        this.actorName = Objects.requireNonNull(actorName, "actorName");
        this.at = Objects.requireNonNull(at, "at");
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public @Nullable Player getActor() {
        return Bukkit.getPlayer(actorId);
    }

    public boolean isSelfInflicted() {
        return actorId.equals(getPlayerId());
    }

    public Instant getAt() {
        return at;
    }
}
