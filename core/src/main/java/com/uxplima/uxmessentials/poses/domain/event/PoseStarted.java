package com.uxplima.uxmessentials.poses.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.poses.domain.PoseSession;

public record PoseStarted(PoseSession session) implements PoseEvent {

    public PoseStarted {
        Objects.requireNonNull(session, "session");
    }
}
