package com.uxplima.uxmessentials.api.view;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record UxmKit(
        String id,
        String displayName,
        Duration cooldown,
        boolean oneTime,
        boolean requiresPermission,
        Optional<String> permissionNode,
        Optional<UxmMoney> cost,
        Optional<String> category,
        int itemCount,
        boolean firstJoin,
        Optional<Integer> stockLimit) {

    public UxmKit {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(permissionNode, "permissionNode");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(stockLimit, "stockLimit");
        if (itemCount < 0) {
            throw new IllegalArgumentException("a kit cannot grant a negative number of items: " + itemCount);
        }
    }

    public boolean isFree() {
        return cost.isEmpty();
    }
}
