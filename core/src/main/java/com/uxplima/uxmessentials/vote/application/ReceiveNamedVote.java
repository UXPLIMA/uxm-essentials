package com.uxplima.uxmessentials.vote.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.ParkedVotes;
import com.uxplima.uxmessentials.vote.domain.ParkedVote;
import com.uxplima.uxmessentials.vote.domain.Vote;

public final class ReceiveNamedVote {

    public static final Duration KEPT_FOR = Duration.ofDays(30);

    private final PlayerLookup players;
    private final ParkedVotes parked;
    private final Supplier<String> bedrockPrefix;
    private final Consumer<Vote> credit;

    public ReceiveNamedVote(
            PlayerLookup players, ParkedVotes parked, Supplier<String> bedrockPrefix, Consumer<Vote> credit) {
        this.players = Objects.requireNonNull(players, "players");
        this.parked = Objects.requireNonNull(parked, "parked");
        this.bedrockPrefix = Objects.requireNonNull(bedrockPrefix, "bedrockPrefix");
        this.credit = Objects.requireNonNull(credit, "credit");
    }

    public Outcome receive(String name, String serviceName, Instant at) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(serviceName, "serviceName");
        Objects.requireNonNull(at, "at");
        NameMatch match = players.matchByName(name);
        Optional<PlayerRef> voter = match.player().or(() -> withPrefix(name));
        if (voter.isPresent()) {
            credit.accept(new Vote(voter.get(), serviceName, at));
            return Outcome.CREDITED;
        }
        parked.forgetOlderThan(at.minus(KEPT_FOR));
        parked.park(new ParkedVote(name, serviceName, at, match instanceof NameMatch.Ambiguous));
        return Outcome.PARKED;
    }

    private Optional<PlayerRef> withPrefix(String name) {
        String prefix = bedrockPrefix.get();
        if (prefix.isEmpty() || name.startsWith(prefix)) {
            return Optional.empty();
        }
        return players.matchByName(prefix + name).player();
    }

    public enum Outcome {
        CREDITED,
        PARKED
    }
}
