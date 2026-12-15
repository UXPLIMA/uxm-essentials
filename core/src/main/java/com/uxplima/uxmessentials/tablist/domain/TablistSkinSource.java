package com.uxplima.uxmessentials.tablist.domain;

import java.util.Objects;
import java.util.Optional;

public sealed interface TablistSkinSource permits TablistSkinSource.Texture, TablistSkinSource.PlayerName {

    record Texture(String value, Optional<String> signature) implements TablistSkinSource {
        public Texture {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(signature, "signature");
            if (value.isBlank()) {
                throw new IllegalArgumentException("a tablist skin texture value must not be blank");
            }
        }
    }

    record PlayerName(String name) implements TablistSkinSource {
        public PlayerName {
            Objects.requireNonNull(name, "name");
            if (name.isBlank()) {
                throw new IllegalArgumentException("a tablist skin player name must not be blank");
            }
        }
    }
}
