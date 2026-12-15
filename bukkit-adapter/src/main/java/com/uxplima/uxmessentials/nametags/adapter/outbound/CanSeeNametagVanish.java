package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.nametags.application.port.NametagVanish;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CanSeeNametagVanish implements NametagVanish {

    @Override
    public boolean canSee(PlayerRef viewer, PlayerRef wearer) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(wearer, "wearer");
        Player viewerPlayer = Bukkit.getPlayer(viewer.uuid());
        Player wearerPlayer = Bukkit.getPlayer(wearer.uuid());
        if (viewerPlayer == null || wearerPlayer == null) {
            return false;
        }
        return viewerPlayer.canSee(wearerPlayer);
    }
}
