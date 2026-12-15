package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class EcoTargets {

    private EcoTargets() {}

    static List<PlayerRef> online() {
        List<PlayerRef> refs = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            refs.add(BukkitRefs.toRef(player));
        }
        return List.copyOf(refs);
    }

    static Optional<PlayerRef> randomOnline(List<PlayerRef> online) {
        if (online.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(online.get(ThreadLocalRandom.current().nextInt(online.size())));
    }
}
