package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitOnlineRoster implements Supplier<List<PlayerRef>> {

    private final Plugin plugin;

    public BukkitOnlineRoster(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @Override
    public List<PlayerRef> get() {
        List<PlayerRef> refs = new ArrayList<>();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            refs.add(BukkitRefs.toRef(player));
        }
        return refs;
    }
}
