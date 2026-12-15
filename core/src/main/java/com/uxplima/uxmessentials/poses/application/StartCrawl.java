package com.uxplima.uxmessentials.poses.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.CrawlView;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.event.PoseStarted;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class StartCrawl {

    private final PoseSessions sessions;
    private final CrawlView crawlView;
    private final PoseRegionGate regionGate;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final boolean crawlEnabled;
    private final PoseCooldown cooldown;

    public StartCrawl(
            PoseSessions sessions,
            CrawlView crawlView,
            PoseRegionGate regionGate,
            DomainEventPublisher events,
            Clock clock,
            boolean crawlEnabled,
            PoseCooldown cooldown) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.crawlView = Objects.requireNonNull(crawlView, "crawlView");
        this.regionGate = Objects.requireNonNull(regionGate, "regionGate");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.crawlEnabled = crawlEnabled;
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
    }

    public CrawlOutcome start(PlayerRef who, Position feet) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(feet, "feet");
        if (!crawlEnabled) {
            return CrawlOutcome.DISABLED;
        }
        if (!regionGate.canPose(who, feet, PoseType.CRAWL)) {
            return CrawlOutcome.DENIED_REGION;
        }
        if (sessions.isPosing(who)) {
            return CrawlOutcome.ALREADY_POSING;
        }
        if (cooldown.remaining(who).isPresent()) {
            return CrawlOutcome.ON_COOLDOWN;
        }
        beginCrawl(who, feet);
        cooldown.stamp(who);
        return CrawlOutcome.STARTED;
    }

    private void beginCrawl(PlayerRef who, Position feet) {
        crawlView.hold(who, feet);
        PoseSession session = new PoseSession(who, PoseType.CRAWL, feet, "crawl", null, clock.instant());
        sessions.start(session);
        events.publish(new PoseStarted(session));
    }

    public enum CrawlOutcome {
        STARTED,

        DISABLED,

        DENIED_REGION,

        ALREADY_POSING,

        ON_COOLDOWN
    }
}
