package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

/**
 * A player's ban was lifted by {@code /unban} or a staff rollback. A ban that runs out by itself is not lifted, so it
 * raises nothing.
 *
 * @param target who was unbanned
 * @param at when the ban was lifted
 */
public record PlayerUnbanned(PlayerRef target, Instant at) implements ModerationEvent {

    public PlayerUnbanned {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(at, "at");
    }
}
