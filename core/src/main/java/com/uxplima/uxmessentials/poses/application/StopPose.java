package com.uxplima.uxmessentials.poses.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.poses.application.port.CrawlView;
import com.uxplima.uxmessentials.poses.application.port.PosePort;
import com.uxplima.uxmessentials.poses.application.port.PoseReturn;
import com.uxplima.uxmessentials.poses.application.port.SeatHandle;
import com.uxplima.uxmessentials.poses.application.port.SeatPort;
import com.uxplima.uxmessentials.poses.application.port.Snores;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.event.PoseEnded;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class StopPose {

    private final PoseSessions sessions;
    private final SeatPort seats;
    private final PosePort poses;
    private final Snores snores;
    private final CrawlView crawlView;
    private final PoseReturn poseReturn;
    private final DomainEventPublisher events;
    private final boolean returnToStart;

    public StopPose(
            PoseSessions sessions,
            SeatPort seats,
            PosePort poses,
            Snores snores,
            CrawlView crawlView,
            PoseReturn poseReturn,
            DomainEventPublisher events,
            boolean returnToStart) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.seats = Objects.requireNonNull(seats, "seats");
        this.poses = Objects.requireNonNull(poses, "poses");
        this.snores = Objects.requireNonNull(snores, "snores");
        this.crawlView = Objects.requireNonNull(crawlView, "crawlView");
        this.poseReturn = Objects.requireNonNull(poseReturn, "poseReturn");
        this.events = Objects.requireNonNull(events, "events");
        this.returnToStart = returnToStart;
    }

    public Optional<PoseSession> stop(PlayerRef who) {
        return stop(who, true);
    }

    public Optional<PoseSession> stop(PlayerRef who, boolean allowReturn) {
        Objects.requireNonNull(who, "who");
        Optional<PoseSession> ended = sessions.stop(who);
        if (ended.isEmpty()) {
            return Optional.empty();
        }
        PoseSession session = ended.get();
        if (session.type() == PoseType.CRAWL) {
            crawlView.release(who);
        } else if (session.target() != null) {
            seats.dismount(who);
        } else {
            seats.removeSeat(SeatHandle.of(session.seatHandle()));
        }
        poses.clearPose(who);
        snores.stopSnoring(who);
        if (allowReturn && returnToStart && session.type() != PoseType.CRAWL) {
            poseReturn.returnTo(who, session.returnLocation());
        }
        events.publish(new PoseEnded(session));
        return ended;
    }
}
