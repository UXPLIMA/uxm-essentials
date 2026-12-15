package com.uxplima.uxmessentials.skin.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.BedrockSkins;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import com.uxplima.uxmessentials.skin.domain.SkinSource;
import org.jspecify.annotations.NullMarked;

/**
 * Decides what a player wears when they join, and hands the answer to whoever is dressing them: the pre-login
 * listener as they connect, or {@code /skin clear} once they are already in the world.
 *
 * <p>Three steps, stopping at the first that resolves:
 *
 * <ol>
 *   <li>the skin stored for that uuid, which is their own choice and needs no network call at all;
 *   <li>for a Bedrock player, their Bedrock skin, written back to the store so the next join is a plain database
 *       read, or when it cannot be read the premium skin of the Java account they linked; for anybody else, the real skin of the paid account with that name, which is what makes a cracked
 *       server look right without anybody typing a command;
 *   <li>an entry from the configured default pool, the same one every time so a player has a face rather than a
 *       new one each join.
 * </ol>
 *
 * <p>A Bedrock player's name is a gamertag, perhaps behind a prefix such as {@code BE_}, so it is never sent to
 * Mojang: the paid account it might match belongs to somebody else, and the call would only spend the login timeout.
 *
 * <p>Every step is fail-soft: a lookup that times out, refuses or throws is logged and falls through to the next,
 * and an empty answer simply leaves the player in the skin the client already had. A skin is never the reason a
 * login fails.
 */
@NullMarked
public final class DressLogin {

    private final SkinRepository repository;
    private final SkinTextures textures;
    private final BedrockSkins bedrock;
    private final SkinConfig config;
    private final Logger log;

    public DressLogin(
            SkinRepository repository, SkinTextures textures, BedrockSkins bedrock, SkinConfig config, Logger log) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.textures = Objects.requireNonNull(textures, "textures");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.config = Objects.requireNonNull(config, "config");
        this.log = Objects.requireNonNull(log, "log");
    }

    public Optional<Dressed> resolve(UUID player, String username) {
        return resolve(player, username, true);
    }

    public Optional<Dressed> worn(UUID player, String username) {
        return resolve(player, username, false);
    }

    private Optional<Dressed> resolve(UUID player, String username, boolean joining) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(username, "username");
        Optional<PlayerSkin> row = failSoft("stored skin", username, () -> repository.find(player));
        Optional<Dressed> stored = row.filter(skin -> !(joining && refreshedOnJoin(skin)))
                .map(skin -> new Dressed(skin.texture(), skin.model(), skin.source()));
        if (stored.isPresent()) {
            return stored;
        }
        boolean bedrockPlayer =
                row.map(skin -> skin.source() instanceof SkinSource.Bedrock).orElse(false) || isBedrock(player);
        Optional<Dressed> own = bedrockPlayer
                ? failSoft("bedrock skin", username, () -> bedrockSkin(player, username, joining))
                        .or(() -> failSoft("linked java skin", username, () -> linkedSkin(player)))
                : failSoft("premium skin", username, () -> premiumSkin(username));
        if (own.isPresent()) {
            return own;
        }
        Optional<Dressed> kept = row.map(skin -> new Dressed(skin.texture(), skin.model(), skin.source()));
        if (kept.isPresent()) {
            return kept;
        }
        return failSoft("default pool", username, () -> poolSkin(player));
    }

    private boolean refreshedOnJoin(PlayerSkin skin) {
        return config.bedrockRefreshOnJoin() && skin.source() instanceof SkinSource.Bedrock;
    }

    private boolean isBedrock(UUID player) {
        try {
            return bedrock.isBedrock(player);
        } catch (RuntimeException failure) {
            log.warn("skin: could not tell whether {} is a Bedrock player ({})", player, failure.toString());
            return false;
        }
    }

    private Optional<Dressed> premiumSkin(String username) {
        if (!config.premiumSkin()) {
            return Optional.empty();
        }
        return textures.fetchNow(username)
                .map(texture -> new Dressed(texture, SkinModel.CLASSIC, new SkinSource.ByName(username)));
    }

    private Optional<Dressed> linkedSkin(UUID player) {
        return bedrock.linkedJava(player).flatMap(java -> premiumSkin(java.name()));
    }

    private Optional<Dressed> bedrockSkin(UUID player, String username, boolean store) {
        if (!config.bedrockSource() || !bedrock.available()) {
            return Optional.empty();
        }
        return bedrock.byPlayer(player).map(texture -> {
            SkinSource source = new SkinSource.Bedrock(player.toString());
            if (store) {
                repository.save(new PlayerSkin(
                        new PlayerRef(player, username), source, texture, SkinModel.CLASSIC, Instant.EPOCH));
            }
            return new Dressed(texture, SkinModel.CLASSIC, source);
        });
    }

    private Optional<Dressed> poolSkin(UUID player) {
        return config.policy()
                .fallbackFor(player)
                .flatMap(name -> textures.fetchNow(name)
                        .map(texture -> new Dressed(texture, SkinModel.CLASSIC, new SkinSource.Fallback(name))));
    }

    private <T> Optional<T> failSoft(String step, String username, Supplier<Optional<T>> step0) {
        try {
            return step0.get();
        } catch (RuntimeException failure) {
            log.warn("skin: the {} lookup for {} failed ({}); falling through", step, username, failure.toString());
            return Optional.empty();
        }
    }

    public record Dressed(SkinTexture texture, SkinModel model, SkinSource source) {

        public Dressed {
            Objects.requireNonNull(texture, "texture");
            Objects.requireNonNull(model, "model");
            Objects.requireNonNull(source, "source");
        }
    }
}
