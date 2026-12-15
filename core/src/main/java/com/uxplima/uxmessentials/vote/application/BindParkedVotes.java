package com.uxplima.uxmessentials.vote.application;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.ParkedVotes;
import com.uxplima.uxmessentials.vote.domain.ParkedVote;
import com.uxplima.uxmessentials.vote.domain.Vote;

public final class BindParkedVotes {

    private final ParkedVotes parked;
    private final Consumer<Vote> credit;

    public BindParkedVotes(ParkedVotes parked, Consumer<Vote> credit) {
        this.parked = Objects.requireNonNull(parked, "parked");
        this.credit = Objects.requireNonNull(credit, "credit");
    }

    public int bind(PlayerRef joiner, String bedrockPrefix) {
        Objects.requireNonNull(joiner, "joiner");
        Objects.requireNonNull(bedrockPrefix, "bedrockPrefix");
        Set<String> names = new LinkedHashSet<>();
        names.add(joiner.name());
        if (!bedrockPrefix.isEmpty()
                && joiner.name().startsWith(bedrockPrefix)
                && joiner.name().length() > bedrockPrefix.length()) {
            names.add(joiner.name().substring(bedrockPrefix.length()));
        }
        int credited = 0;
        for (ParkedVote vote : parked.take(names)) {
            credit.accept(new Vote(joiner, vote.serviceName(), vote.at()));
            credited++;
        }
        return credited;
    }
}
