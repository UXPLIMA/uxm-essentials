package com.uxplima.uxmessentials.skin.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NamedSkins {

    private final PlayerLookup players;
    private final DressLogin dressLogin;
    private final SkinTextures textures;

    public NamedSkins(PlayerLookup players, DressLogin dressLogin, SkinTextures textures) {
        this.players = Objects.requireNonNull(players, "players");
        this.dressLogin = Objects.requireNonNull(dressLogin, "dressLogin");
        this.textures = Objects.requireNonNull(textures, "textures");
    }

    public Optional<SkinTexture> byName(String name) {
        Objects.requireNonNull(name, "name");
        Optional<PlayerRef> known = players.findByName(name);
        if (known.isPresent()) {
            Optional<SkinTexture> worn =
                    dressLogin.worn(known.get().uuid(), known.get().name()).map(DressLogin.Dressed::texture);
            if (worn.isPresent()) {
                return worn;
            }
        }
        return textures.fetchNow(name);
    }
}
