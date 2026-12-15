package com.uxplima.uxmessentials.persistence.vote;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.vote.application.port.ParkedVotes;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VoteRepositories {

    private VoteRepositories() {}

    public static VoteRepository cached(Persistence persistence, Logger log) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedVoteRepository(new JooqVoteRepository(persistence.dsl(), log));
    }

    public static CachedVoteRepository cachedConcrete(Persistence persistence, Logger log) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedVoteRepository(new JooqVoteRepository(persistence.dsl(), log));
    }

    public static ParkedVotes parked(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqParkedVotes(persistence.dsl());
    }
}
