package com.uxplima.uxmessentials.vote.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import com.uxplima.uxmessentials.vote.domain.ParkedVote;

public interface ParkedVotes {

    void park(ParkedVote vote);

    List<ParkedVote> take(Set<String> names);

    int forgetOlderThan(Instant cutoff);
}
