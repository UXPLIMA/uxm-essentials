package com.uxplima.uxmessentials.shared.adapter.outbound.ledger;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.kits.adapter.outbound.PdcKitClaims;
import com.uxplima.uxmessentials.shared.adapter.outbound.cooldown.PdcCooldowns;
import com.uxplima.uxmessentials.shared.application.ledger.LocalClaims;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcLocalClaims {

    private final Plugin plugin;
    private final NamespacedKey carriedKey;

    public PdcLocalClaims(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.carriedKey = new NamespacedKey(plugin, "network-claims-carried");
    }

    public boolean carried(Player player) {
        return player.getPersistentDataContainer().has(carriedKey, PersistentDataType.BYTE);
    }

    public void markCarried(Player player) {
        player.getPersistentDataContainer().set(carriedKey, PersistentDataType.BYTE, (byte) 1);
    }

    public LocalClaims read(Player player) {
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        String namespace = carriedKey.getNamespace();
        Map<String, Long> cooldowns = new HashMap<>();
        for (NamespacedKey key : pdc.getKeys()) {
            String path = key.getKey();
            if (!key.getNamespace().equals(namespace)
                    || !path.startsWith(PdcCooldowns.KEY_PREFIX)
                    || !pdc.has(key, PersistentDataType.LONG)) {
                continue;
            }
            Long readyAt = pdc.get(key, PersistentDataType.LONG);
            if (readyAt != null) {
                cooldowns.put(path.substring(PdcCooldowns.KEY_PREFIX.length()), readyAt);
            }
        }
        return new LocalClaims(PdcKitClaims.claimedIds(plugin, pdc), cooldowns);
    }
}
