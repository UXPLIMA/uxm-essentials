package com.uxplima.uxmessentials.vote.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.domain.event.VoteReceived;

public final class PayRemoteVote {

    private final ApplyQueuedRewards queued;
    private final DomainEventPublisher events;

    public PayRemoteVote(ApplyQueuedRewards queued, DomainEventPublisher events) {
        this.queued = Objects.requireNonNull(queued, "queued");
        this.events = Objects.requireNonNull(events, "events");
    }

    public int pay(PlayerRef voter, String serviceName) {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(serviceName, "serviceName");
        int paid = queued.applyFor(voter);
        events.publish(new VoteReceived(voter, serviceName));
        return paid;
    }
}
