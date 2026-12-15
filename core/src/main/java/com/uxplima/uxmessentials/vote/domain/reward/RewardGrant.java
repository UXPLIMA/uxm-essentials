package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.List;
import java.util.Objects;

public record RewardGrant(
        List<String> commands, List<String> messages, List<String> broadcasts, List<ItemReward> items) {

    public RewardGrant {
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(broadcasts, "broadcasts");
        Objects.requireNonNull(items, "items");
        commands = List.copyOf(commands);
        messages = List.copyOf(messages);
        broadcasts = List.copyOf(broadcasts);
        items = List.copyOf(items);
    }

    public static RewardGrant of(RewardSpec spec) {
        Objects.requireNonNull(spec, "spec");
        return new RewardGrant(spec.commands(), spec.messages(), spec.broadcasts(), spec.items());
    }
}
