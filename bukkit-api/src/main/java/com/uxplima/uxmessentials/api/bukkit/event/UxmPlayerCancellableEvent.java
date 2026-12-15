package com.uxplima.uxmessentials.api.bukkit.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmPlayerCancellableEvent extends UxmCancellableEvent {

    private final UUID subjectId;
    private final String subjectName;

    protected UxmPlayerCancellableEvent(UUID subjectId, String subjectName) {
        this.subjectId = Objects.requireNonNull(subjectId, "subjectId");
        this.subjectName = Objects.requireNonNull(subjectName, "subjectName");
    }

    public UUID getPlayerId() {
        return subjectId;
    }

    public String getPlayerName() {
        return subjectName;
    }

    public OfflinePlayer getOfflinePlayer() {
        return Bukkit.getOfflinePlayer(subjectId);
    }
}
