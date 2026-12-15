package com.uxplima.uxmessentials.vote.application;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.RewardApplier;
import com.uxplima.uxmessentials.vote.application.port.VoteAudience;
import com.uxplima.uxmessentials.vote.application.port.VoteBroadcaster;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.event.VotePartyTriggered;
import com.uxplima.uxmessentials.vote.domain.reward.RewardGrant;
import org.jspecify.annotations.Nullable;

final class PartyService {

    private final VoteRepository repository;
    private final RewardApplier applier;
    private final VoteAudience audience;
    private final VoteBroadcaster broadcaster;
    private final Set<BroadcastChannel> channels;
    private final DomainEventPublisher events;
    private final PartyConfig party;

    PartyService(
            VoteRepository repository,
            RewardApplier applier,
            VoteAudience audience,
            VoteBroadcaster broadcaster,
            Set<BroadcastChannel> channels,
            DomainEventPublisher events,
            PartyConfig party) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.applier = Objects.requireNonNull(applier, "applier");
        this.audience = Objects.requireNonNull(audience, "audience");
        this.broadcaster = Objects.requireNonNull(broadcaster, "broadcaster");
        this.channels = Set.copyOf(Objects.requireNonNull(channels, "channels"));
        this.events = Objects.requireNonNull(events, "events");
        this.party = Objects.requireNonNull(party, "party");
    }

    void fire(int effectiveThreshold) {
        RewardGrant partyGrant = RewardGrant.of(party.reward());
        Collection<PlayerRef> online = audience.online();
        Set<UUID> participants = party.onlyVoters() ? repository.partyParticipants() : null;

        for (PlayerRef player : online) {
            if (participants == null || participants.contains(player.uuid())) {
                applier.apply(player, true, partyGrant);
            }
        }

        broadcaster.broadcast(
                VoteMessageKey.VOTEPARTY_REACHED, Map.of("threshold", Integer.toString(effectiveThreshold)), channels);

        events.publish(new VotePartyTriggered(effectiveThreshold, participants != null, absent(participants, online)));
        repository.clearPartyParticipants();

        if (party.escalateBy() > 0) {
            repository.setThresholdOverride(effectiveThreshold + party.escalateBy());
        } else {
            repository.setThresholdOverride(0);
        }
    }

    private static Set<UUID> absent(@Nullable Set<UUID> participants, Collection<PlayerRef> online) {
        if (participants == null) {
            return Set.of();
        }
        Set<UUID> absent = new HashSet<>(participants);
        for (PlayerRef player : online) {
            absent.remove(player.uuid());
        }
        return absent;
    }

    int effectiveThreshold() {
        int override = repository.thresholdOverride();
        return override > 0 ? override : party.baseThreshold();
    }
}
