package com.uxplima.uxmessentials.vote.application;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.RewardApplier;
import com.uxplima.uxmessentials.vote.application.port.VoteAudience;
import com.uxplima.uxmessentials.vote.application.port.VoteBroadcaster;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;

public final class AddPartyCount {

    private final VoteRepository repository;
    private final PartyService partyService;
    private final Notifier notifier;

    public AddPartyCount(
            VoteRepository repository,
            RewardApplier applier,
            VoteAudience audience,
            Notifier notifier,
            VoteBroadcaster broadcaster,
            Set<BroadcastChannel> channels,
            DomainEventPublisher events,
            PartyConfig party) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        Objects.requireNonNull(applier, "applier");
        Objects.requireNonNull(audience, "audience");
        Objects.requireNonNull(broadcaster, "broadcaster");
        Objects.requireNonNull(channels, "channels");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(party, "party");
        this.partyService = new PartyService(repository, applier, audience, broadcaster, channels, events, party);
    }

    public void add(PlayerRef actor, int amount) {
        Objects.requireNonNull(actor, "actor");
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be at least one: " + amount);
        }
        int newCount = repository.partyCount() + amount;
        int threshold = partyService.effectiveThreshold();
        if (newCount >= threshold) {
            repository.setPartyCount(newCount);
            if (repository.claimPartyFire(threshold)) {
                partyService.fire(threshold);
            }
        } else {
            repository.setPartyCount(newCount);
            notifier.send(actor, VoteMessageKey.VOTEPARTY_COUNT_SET, Map.of("count", Integer.toString(newCount)));
        }
    }
}
