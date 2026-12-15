package com.uxplima.uxmessentials.poses.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class PoseSessions {

    private final ConcurrentHashMap<UUID, PoseSession> sessions = new ConcurrentHashMap<>();

    public Optional<PoseSession> start(PoseSession session) {
        Objects.requireNonNull(session, "session");
        return Optional.ofNullable(sessions.put(session.subject().uuid(), session));
    }

    public Optional<PoseSession> stop(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(sessions.remove(who.uuid()));
    }

    public Optional<PoseSession> current(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(sessions.get(who.uuid()));
    }

    public boolean isPosing(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return sessions.containsKey(who.uuid());
    }

    public List<PlayerRef> ridersOf(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        return sessions.values().stream()
                .filter(session -> target.equals(session.target()))
                .map(PoseSession::subject)
                .toList();
    }

    public int size() {
        return sessions.size();
    }

    public void clear() {
        sessions.clear();
    }
}
