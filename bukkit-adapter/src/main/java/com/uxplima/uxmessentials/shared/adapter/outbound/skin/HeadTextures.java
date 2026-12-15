package com.uxplima.uxmessentials.shared.adapter.outbound.skin;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HeadTextures {

    private static final String TEXTURES = "textures";
    private static final int MOJANG_UUID_VERSION = 4;

    private final PlayerLookup players;
    private final StoredSkins stored;
    private final SkinTextures mojang;

    public HeadTextures(PlayerLookup players, StoredSkins stored, SkinTextures mojang) {
        this.players = Objects.requireNonNull(players, "players");
        this.stored = Objects.requireNonNull(stored, "stored");
        this.mojang = Objects.requireNonNull(mojang, "mojang");
    }

    public Optional<SkinTexture> of(PlayerRef account) {
        Objects.requireNonNull(account, "account");
        Optional<SkinTexture> chosen = stored.of(account.uuid());
        if (chosen.isPresent()) {
            return chosen;
        }
        return account.uuid().version() == MOJANG_UUID_VERSION ? mojang.fetchNow(account.name()) : Optional.empty();
    }

    public Optional<SkinTexture> unknown(String name) {
        Objects.requireNonNull(name, "name");
        return players.nameCase() == NameCase.INSENSITIVE ? mojang.fetchNow(name) : Optional.empty();
    }

    public static Optional<SkinTexture> worn(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        for (ProfileProperty property : profile.getProperties()) {
            if (TEXTURES.equals(property.getName())) {
                return Optional.of(new SkinTexture(property.getValue(), property.getSignature()));
            }
        }
        return Optional.empty();
    }

    @FunctionalInterface
    public interface StoredSkins {

        Optional<SkinTexture> of(UUID account);

        static StoredSkins none() {
            return account -> Optional.empty();
        }
    }
}
