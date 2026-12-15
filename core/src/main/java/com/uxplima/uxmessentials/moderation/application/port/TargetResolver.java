package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TargetResolver {

    NameMatch resolve(String name);

    default Optional<PlayerRef> neverJoined(String typed) {
        return Optional.empty();
    }

    default NameMatch resolveOrNeverJoined(String name) {
        NameMatch match = resolve(name);
        return match instanceof NameMatch.Unknown ? NameMatch.of(neverJoined(name)) : match;
    }
}
