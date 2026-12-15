package com.uxplima.uxmessentials.skin.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface SkinRepository {

    Optional<PlayerSkin> find(UUID player);

    void save(PlayerSkin skin);

    void delete(UUID player);
}
