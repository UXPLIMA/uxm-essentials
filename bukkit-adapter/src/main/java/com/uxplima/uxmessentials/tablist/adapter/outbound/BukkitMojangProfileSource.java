package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlineByName;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitMojangProfileSource implements MojangProfileSource {

    private static final String TEXTURES_PROPERTY = "textures";

    private final SkinTextures skins;
    private final PlayerLookup players;

    public BukkitMojangProfileSource(SkinTextures skins, PlayerLookup players) {
        this.skins = Objects.requireNonNull(skins, "skins");
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public Optional<TabSkin> onlineTexture(String name) {
        Player online = OnlineByName.player(players, name);
        if (online == null) {
            return Optional.empty();
        }
        return textureOf(online.getPlayerProfile());
    }

    @Override
    public Optional<TabSkin> fetchTexture(String name) {
        Optional<SkinTexture> fetched = skins.fetchNow(name);
        return fetched.map(texture -> new TabSkin(texture.value(), texture.signature()));
    }

    private static Optional<TabSkin> textureOf(PlayerProfile profile) {
        for (ProfileProperty property : profile.getProperties()) {
            if (TEXTURES_PROPERTY.equals(property.getName())) {
                @Nullable String signature = property.getSignature();
                return Optional.of(new TabSkin(property.getValue(), signature));
            }
        }
        return Optional.empty();
    }
}
