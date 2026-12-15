package com.uxplima.uxmessentials.poses.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.poses.domain.PoseSession;

public record PoseEnded(PoseSession session) implements PoseEvent {

    public PoseEnded {
        Objects.requireNonNull(session, "session");
    }
}
