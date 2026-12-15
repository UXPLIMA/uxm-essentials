package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ItemReward(String material, int amount, Optional<String> name, List<String> lore) {

    public ItemReward {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        if (material.isBlank()) {
            throw new IllegalArgumentException("material must not be blank");
        }
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be at least one: " + amount);
        }
        lore = List.copyOf(lore);
    }
}
