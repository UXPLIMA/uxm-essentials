package com.uxplima.uxmessentials.api.bukkit.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class UxmPlayerEvent extends UxmEvent {

    private final UUID subjectId;
    private final String subjectName;

    protected UxmPlayerEvent(UUID subjectId, String subjectName) {
        this.subjectId = Objects.requireNonNull(subjectId, "subjectId");
        this.subjectName = Objects.requireNonNull(subjectName, "subjectName");
    }

    public UUID getPlayerId() {
        return subjectId;
    }

    public String getPlayerName() {
        return subjectName;
    }

    public @Nullable Player getPlayer() {
        return Bukkit.getPlayer(subjectId);
    }

    public OfflinePlayer getOfflinePlayer() {
        return Bukkit.getOfflinePlayer(subjectId);
    }
}
