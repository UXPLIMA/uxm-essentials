package com.uxplima.uxmessentials.api.query;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmPlayerState;

public interface UxmPlayerStateQuery {

    Optional<UxmPlayerState> of(UUID playerId);
}
