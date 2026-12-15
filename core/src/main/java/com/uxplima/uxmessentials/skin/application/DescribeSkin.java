package com.uxplima.uxmessentials.skin.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.skin.domain.SkinModel;
import com.uxplima.uxmessentials.skin.domain.SkinSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DescribeSkin {

    private final SkinRepository repository;

    public DescribeSkin(SkinRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Optional<Description> describe(UUID player) {
        Objects.requireNonNull(player, "player");
        return repository.find(player).map(DescribeSkin::describe);
    }

    private static Description describe(PlayerSkin skin) {
        return new Description(skin.source(), skin.model(), skin.appliedAt());
    }

    public record Description(SkinSource source, SkinModel model, Instant appliedAt) {

        public Description {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(model, "model");
            Objects.requireNonNull(appliedAt, "appliedAt");
        }
    }
}
