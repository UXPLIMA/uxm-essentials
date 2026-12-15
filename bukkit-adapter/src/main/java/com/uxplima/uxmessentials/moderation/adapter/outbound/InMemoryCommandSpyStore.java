package com.uxplima.uxmessentials.moderation.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.moderation.application.port.CommandSpyStore;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryCommandSpyStore implements CommandSpyStore {

    private final Set<UUID> spies = ConcurrentHashMap.newKeySet();

    @Override
    public boolean isSpying(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return spies.contains(who.uuid());
    }

    @Override
    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (spies.remove(who.uuid())) {
            return false;
        }
        spies.add(who.uuid());
        return true;
    }

    @Override
    public List<PlayerRef> activeSpies() {
        List<PlayerRef> online = new ArrayList<>();
        for (UUID id : spies) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                online.add(BukkitRefs.toRef(player));
            }
        }
        return List.copyOf(online);
    }

    public void clear() {
        spies.clear();
    }
}
