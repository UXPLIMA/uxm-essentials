package com.uxplima.uxmessentials.skin.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DropSkin {

    private final SkinRepository repository;
    private final DressLogin dressLogin;
    private final SkinView view;
    private final PlayerLookup players;

    public DropSkin(SkinRepository repository, DressLogin dressLogin, SkinView view, PlayerLookup players) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dressLogin = Objects.requireNonNull(dressLogin, "dressLogin");
        this.view = Objects.requireNonNull(view, "view");
        this.players = Objects.requireNonNull(players, "players");
    }

    public Outcome drop(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        if (repository.find(player.uuid()).isEmpty()) {
            return Outcome.NOTHING_STORED;
        }
        repository.delete(player.uuid());
        if (players.isOnline(player.uuid())) {
            dressLogin
                    .resolve(player.uuid(), player.name())
                    .ifPresent(dressed -> view.apply(player, dressed.texture(), dressed.model()));
        }
        return Outcome.DROPPED;
    }

    public enum Outcome {
        DROPPED,
        NOTHING_STORED
    }
}
