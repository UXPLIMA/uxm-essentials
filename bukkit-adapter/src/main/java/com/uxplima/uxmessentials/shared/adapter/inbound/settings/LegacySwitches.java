package com.uxplima.uxmessentials.shared.adapter.inbound.settings;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.settings.PlayerSwitches;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LegacySwitches implements Listener {

    private final PlayerSwitches switches;
    private final Map<NamespacedKey, String> offFlags;

    public LegacySwitches(Plugin plugin, PlayerSwitches switches, Map<String, String> offFlags) {
        Objects.requireNonNull(plugin, "plugin");
        this.switches = Objects.requireNonNull(switches, "switches");
        Map<NamespacedKey, String> keys = new HashMap<>();
        offFlags.forEach((key, name) -> keys.put(new NamespacedKey(plugin, key), name));
        this.offFlags = Map.copyOf(keys);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (!switches.ready(id)) {
            return;
        }
        PersistentDataContainer data = player.getPersistentDataContainer();
        offFlags.forEach((key, name) -> {
            if (!data.has(key)) {
                return;
            }
            if (switches.stored(id, name)) {
                data.remove(key);
            } else if (PdcFlag.get(data, key)) {
                switches.adopt(id, name, false);
            } else {
                data.remove(key);
            }
        });
    }
}
