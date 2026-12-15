package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.kits.application.port.KitUnlockStore;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcKitUnlocks implements KitUnlockStore {

    private static final String UNLOCK_PREFIX = "kit-unlocked-";

    private final Plugin plugin;
    private final ConcurrentHashMap<String, NamespacedKey> keys = new ConcurrentHashMap<>();

    public PdcKitUnlocks(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @Override
    public boolean hasUnlocked(PlayerRef who, KitId kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return false;
        }
        return PdcFlag.has(player.getPersistentDataContainer(), keyFor(kit));
    }

    @Override
    public void markUnlocked(PlayerRef who, KitId kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null) {
            return;
        }
        PdcFlag.set(player.getPersistentDataContainer(), keyFor(kit), true);
    }

    private NamespacedKey keyFor(KitId kit) {
        return keys.computeIfAbsent(kit.value(), id -> new NamespacedKey(plugin, UNLOCK_PREFIX + sanitize(id)));
    }

    private static String sanitize(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            boolean legal = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-';
            out.append(legal ? c : '_');
        }
        return out.toString();
    }
}
