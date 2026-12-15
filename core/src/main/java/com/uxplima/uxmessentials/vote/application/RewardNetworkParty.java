package com.uxplima.uxmessentials.vote.application;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.RewardApplier;
import com.uxplima.uxmessentials.vote.application.port.VoteAudience;
import com.uxplima.uxmessentials.vote.domain.reward.RewardGrant;

public final class RewardNetworkParty {

    private final RewardApplier applier;
    private final VoteAudience audience;
    private final PartyConfig party;

    public RewardNetworkParty(RewardApplier applier, VoteAudience audience, PartyConfig party) {
        this.applier = Objects.requireNonNull(applier, "applier");
        this.audience = Objects.requireNonNull(audience, "audience");
        this.party = Objects.requireNonNull(party, "party");
    }

    public void rewardEveryone() {
        reward(player -> true);
    }

    public void rewardVoters(Set<UUID> voters) {
        Set<UUID> eligible = Set.copyOf(Objects.requireNonNull(voters, "voters"));
        reward(player -> eligible.contains(player.uuid()));
    }

    private void reward(Predicate<PlayerRef> eligible) {
        if (!party.networkRewards()) {
            return;
        }
        RewardGrant grant = RewardGrant.of(party.reward());
        for (PlayerRef player : audience.online()) {
            if (eligible.test(player)) {
                applier.apply(player, true, grant);
            }
        }
    }
}
