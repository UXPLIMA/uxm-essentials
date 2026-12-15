package com.uxplima.uxmessentials.skin.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmessentials.skin.domain.PlayerSkin;
import com.uxplima.uxmessentials.skin.domain.SkinSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DressBedrockArrival {

    private final SkinRepository repository;
    private final DressLogin dressLogin;
    private final SkinView view;
    private final SkinConfig config;

    public DressBedrockArrival(SkinRepository repository, DressLogin dressLogin, SkinView view, SkinConfig config) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dressLogin = Objects.requireNonNull(dressLogin, "dressLogin");
        this.view = Objects.requireNonNull(view, "view");
        this.config = Objects.requireNonNull(config, "config");
    }

    public void arrived(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        Optional<PlayerSkin> stored = repository.find(player.uuid());
        boolean readAgain = stored.map(
                        skin -> skin.source() instanceof SkinSource.Bedrock && config.bedrockRefreshOnJoin())
                .orElse(true);
        if (!readAgain) {
            return;
        }
        dressLogin
                .resolve(player.uuid(), player.name())
                .filter(dressed -> dressed.source() instanceof SkinSource.Bedrock)
                .ifPresent(dressed -> view.apply(player, dressed.texture(), dressed.model()));
    }
}
