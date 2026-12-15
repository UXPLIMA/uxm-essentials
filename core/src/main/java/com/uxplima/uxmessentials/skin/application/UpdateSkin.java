package com.uxplima.uxmessentials.skin.application;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.SkinTextures;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.application.port.BedrockSkins;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinUploads;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.skin.domain.SkinSource;
import com.uxplima.uxmessentials.skin.domain.event.SkinChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UpdateSkin {

    private final SkinRepository repository;
    private final SkinTextures textures;
    private final NamedSkins names;
    private final BedrockSkins bedrock;
    private final SkinUploads uploads;
    private final SkinView view;
    private final DomainEventPublisher events;
    private final Clock clock;

    public UpdateSkin(
            SkinRepository repository,
            SkinTextures textures,
            NamedSkins names,
            BedrockSkins bedrock,
            SkinUploads uploads,
            SkinView view,
            DomainEventPublisher events,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.textures = Objects.requireNonNull(textures, "textures");
        this.names = Objects.requireNonNull(names, "names");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.uploads = Objects.requireNonNull(uploads, "uploads");
        this.view = Objects.requireNonNull(view, "view");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome update(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        Optional<PlayerSkin> stored = repository.find(target.uuid());
        if (stored.isEmpty()) {
            return Outcome.NOTHING_STORED;
        }
        PlayerSkin skin = stored.get();
        Optional<SkinTexture> fresh = resolve(target, skin);
        if (fresh.isEmpty()) {
            return Outcome.LOOKUP_FAILED;
        }
        PlayerSkin updated = new PlayerSkin(target, skin.source(), fresh.get(), skin.model(), clock.instant());
        repository.save(updated);
        view.apply(target, updated.texture(), updated.model());
        events.publish(new SkinChanged(target, updated.source(), updated.appliedAt()));
        return Outcome.UPDATED;
    }

    private Optional<SkinTexture> resolve(PlayerRef target, PlayerSkin skin) {
        return switch (skin.source()) {
            case SkinSource.ByName name -> {
                textures.purge(name.username());
                yield names.byName(name.username());
            }
            case SkinSource.ByUrl url -> uploads.fromUrl(url.url(), skin.model());
            case SkinSource.ByFile file -> uploads.fromFile(file.fileName(), skin.model());
            case SkinSource.Bedrock ignored -> bedrock.byPlayer(target.uuid());
            case SkinSource.Fallback ignored -> Optional.empty();
        };
    }

    public enum Outcome {
        UPDATED,
        NOTHING_STORED,
        LOOKUP_FAILED
    }
}
