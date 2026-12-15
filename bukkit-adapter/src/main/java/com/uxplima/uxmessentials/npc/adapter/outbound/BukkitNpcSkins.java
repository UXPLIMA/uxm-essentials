package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.Optional;

import org.bukkit.entity.Player;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.uxplima.uxmessentials.npc.domain.NpcSkin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitNpcSkins {

    private static final String TEXTURES_PROPERTY = "textures";

    private BukkitNpcSkins() {}

    public static Optional<NpcSkin> of(Player player) {
        return of(player.getPlayerProfile());
    }

    private static Optional<NpcSkin> of(PlayerProfile profile) {
        for (ProfileProperty property : profile.getProperties()) {
            if (TEXTURES_PROPERTY.equals(property.getName())) {
                return Optional.of(new NpcSkin(property.getValue(), property.getSignature()));
            }
        }
        return Optional.empty();
    }
}
