package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRanking;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RepositoryVotePlaceholders implements VotePlaceholders {

    private static final int LEADERBOARD_LIMIT = 100;

    private final VoteRepository repository;
    private final int baseThreshold;
    private final Function<UUID, String> nameResolver;

    public RepositoryVotePlaceholders(
            VoteRepository repository, int baseThreshold, Function<UUID, String> nameResolver) {
        this.repository = Objects.requireNonNull(repository, "repository");
        if (baseThreshold < 1) {
            throw new IllegalArgumentException("baseThreshold must be at least one: " + baseThreshold);
        }
        this.baseThreshold = baseThreshold;
        this.nameResolver = Objects.requireNonNull(nameResolver, "nameResolver");
    }

    @Override
    public long countFor(PlayerRef who, VotePeriod period) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(period, "period");
        return repository.totalsOf(who).countFor(period);
    }

    @Override
    public long currentStreak(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return repository.totalsOf(who).currentStreak();
    }

    @Override
    public long bestStreak(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return repository.totalsOf(who).bestStreak();
    }

    @Override
    public int partyCount() {
        return repository.partyCount();
    }

    @Override
    public int partyThreshold() {
        int override = repository.thresholdOverride();
        return override > 0 ? override : baseThreshold;
    }

    @Override
    public Optional<VoteRanking> topAt(VotePeriod period, int rank) {
        Objects.requireNonNull(period, "period");
        if (rank < 1) {
            return Optional.empty();
        }
        List<VoteRanking> rows = repository.topVoters(period, LEADERBOARD_LIMIT);
        int index = rank - 1;
        if (index >= rows.size()) {
            return Optional.empty();
        }
        return Optional.of(withResolvedName(rows.get(index)));
    }

    private VoteRanking withResolvedName(VoteRanking row) {
        UUID uuid = row.player().uuid();
        String resolved = nameResolver.apply(uuid);
        return new VoteRanking(new PlayerRef(uuid, resolved), row.votes());
    }

    @Override
    public OptionalInt positionOf(PlayerRef who, VotePeriod period) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(period, "period");
        List<VoteRanking> rows = repository.topVoters(period, LEADERBOARD_LIMIT);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).player().uuid().equals(who.uuid())) {
                return OptionalInt.of(i + 1);
            }
        }
        return OptionalInt.empty();
    }
}
