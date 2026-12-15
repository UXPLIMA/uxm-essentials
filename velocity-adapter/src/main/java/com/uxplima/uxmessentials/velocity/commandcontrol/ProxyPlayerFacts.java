package com.uxplima.uxmessentials.velocity.commandcontrol;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.commandcontrol.domain.PlayerFacts;
import com.velocitypowered.api.proxy.Player;

public final class ProxyPlayerFacts implements PlayerFacts {

    private final Player player;
    private final ProxyGroupSource groups;

    public ProxyPlayerFacts(Player player, ProxyGroupSource groups) {
        this.player = Objects.requireNonNull(player, "player");
        this.groups = Objects.requireNonNull(groups, "groups");
    }

    @Override
    public Optional<String> group() {
        return groups.groupOf(player.getUniqueId());
    }

    @Override
    public boolean hasPermission(String node) {
        Objects.requireNonNull(node, "node");
        return player.hasPermission(node);
    }
}
