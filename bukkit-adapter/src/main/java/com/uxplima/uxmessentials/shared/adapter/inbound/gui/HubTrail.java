package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HubTrail {
    private final Map<UUID, String> entries = new ConcurrentHashMap<>();
    private volatile @Nullable BiConsumer<Player, PlayerRef> hub;

    void attach(BiConsumer<Player, PlayerRef> hub) {
        this.hub = Objects.requireNonNull(hub, "hub");
    }

    public void enter(UUID player, String entryId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(entryId, "entryId");
        entries.put(player, entryId);
    }

    public boolean cameFrom(UUID player, String entryId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(entryId, "entryId");
        return entryId.equals(entries.get(player));
    }

    public void clear(UUID player) {
        Objects.requireNonNull(player, "player");
        entries.remove(player);
    }

    public void back(Player player) {
        Objects.requireNonNull(player, "player");
        clear(player.getUniqueId());
        BiConsumer<Player, PlayerRef> opener = hub;
        if (opener == null) {
            player.closeInventory();
            return;
        }
        opener.accept(player, BukkitRefs.toRef(player));
    }
}
