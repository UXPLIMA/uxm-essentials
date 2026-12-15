package com.uxplima.uxmessentials.poses.application;

import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PosePort;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class RevealPoser {

    public enum Outcome {
        REVEALED,
        NOTHING_TO_REVEAL
    }

    private final PoseSessions sessions;
    private final StopPose stopPose;
    private final PosePort poses;

    public RevealPoser(PoseSessions sessions, StopPose stopPose, PosePort poses) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.stopPose = Objects.requireNonNull(stopPose, "stopPose");
        this.poses = Objects.requireNonNull(poses, "poses");
    }

    public Outcome reveal(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        boolean posing = sessions.isPosing(who);
        if (posing) {
            stopPose.stop(who, false);
        }
        boolean undone = poses.reveal(who);
        return posing || undone ? Outcome.REVEALED : Outcome.NOTHING_TO_REVEAL;
    }
}
