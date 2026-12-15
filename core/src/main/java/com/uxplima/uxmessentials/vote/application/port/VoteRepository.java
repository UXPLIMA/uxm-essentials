package com.uxplima.uxmessentials.vote.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.domain.QueuedReward;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;
import com.uxplima.uxmessentials.vote.domain.VoteTally;

public interface VoteRepository {

    int partyCount();

    void setPartyCount(int count);

    int incrementAndGetPartyCount();

    void enqueue(QueuedReward reward);

    List<QueuedReward> drainFor(PlayerRef player);

    boolean hasPending(PlayerRef player);

    int queuedCount(PlayerRef player);

    VoteTally totalsOf(PlayerRef player);

    void saveTotals(PlayerRef player, VoteTally tally);

    Map<UUID, VoteTally> allTotals();

    List<VoteRanking> topVoters(VotePeriod period, int limit);

    void markPartyParticipant(PlayerRef player);

    Set<UUID> partyParticipants();

    void clearPartyParticipants();

    long partyPeriodKey();

    void setPartyPeriodKey(long key);

    int thresholdOverride();

    void setThresholdOverride(int override);

    boolean claimPartyFire(int threshold);

    void resetTotals(PlayerRef player);

    Optional<Instant> lastVoteAtSite(PlayerRef player, String site);

    void recordLastVoteAtSite(PlayerRef player, String site, Instant at);
}
