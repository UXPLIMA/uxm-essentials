package com.uxplima.uxmessentials.skin.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface BedrockSkins {

    Optional<SkinTexture> byPlayer(UUID player);

    boolean available();

    boolean isBedrock(UUID player);

    default Optional<PlayerRef> linkedJava(UUID player) {
        return Optional.empty();
    }

    static BedrockSkins none() {
        return new BedrockSkins() {
            @Override
            public Optional<SkinTexture> byPlayer(UUID player) {
                return Optional.empty();
            }

            @Override
            public boolean available() {
                return false;
            }

            @Override
            public boolean isBedrock(UUID player) {
                return false;
            }
        };
    }
}
