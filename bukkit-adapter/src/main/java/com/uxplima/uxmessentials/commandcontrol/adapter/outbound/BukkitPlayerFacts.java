package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.commandcontrol.domain.PlayerFacts;
import com.uxplima.uxmessentials.shared.adapter.outbound.permission.CatalogPermissionCheck;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitPlayerFacts implements PlayerFacts {

    private final Player player;
    private final PlayerGroupSource groups;
    private boolean resolved;
    private Optional<String> resolvedGroup = Optional.empty();

    public BukkitPlayerFacts(Player player, PlayerGroupSource groups) {
        this.player = Objects.requireNonNull(player, "player");
        this.groups = Objects.requireNonNull(groups, "groups");
    }

    @Override
    public Optional<String> group() {
        if (!resolved) {
            resolvedGroup = groups.groupOf(player.getUniqueId());
            resolved = true;
        }
        return resolvedGroup;
    }

    @Override
    public boolean hasPermission(String node) {
        Objects.requireNonNull(node, "node");
        return CatalogPermissionCheck.has(player, node);
    }
}
