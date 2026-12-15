package com.uxplima.uxmessentials.vote.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;

public final class SetPartyCount {

    private final VoteRepository repository;
    private final Notifier notifier;

    public SetPartyCount(VoteRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void set(PlayerRef actor, int count) {
        Objects.requireNonNull(actor, "actor");
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative: " + count);
        }
        repository.setPartyCount(count);
        repository.setThresholdOverride(0);
        notifier.send(actor, VoteMessageKey.VOTEPARTY_COUNT_SET, Map.of("count", Integer.toString(count)));
    }
}
