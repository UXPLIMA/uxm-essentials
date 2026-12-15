package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.NametagsPlaceholders;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenterNametagsPlaceholders implements NametagsPlaceholders {

    private final PacketNametagPresenter presenter;

    public PresenterNametagsPlaceholders(PacketNametagPresenter presenter) {
        this.presenter = Objects.requireNonNull(presenter, "presenter");
    }

    @Override
    public Optional<String> format(PlayerRef who) {
        return presenter.appliedFormat(Objects.requireNonNull(who, "who"));
    }
}
