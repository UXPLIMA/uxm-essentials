package com.uxplima.uxmessentials.shared.adapter.outbound.meta;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public final class PlayerMeta {

    private final Plugin plugin;
    private final ConcurrentHashMap<String, NamespacedKey> keys = new ConcurrentHashMap<>();

    public PlayerMeta(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public Optional<String> get(Player player, String key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable(player.getPersistentDataContainer().get(keyFor(key), PersistentDataType.STRING));
    }

    public void set(Player player, String key, String value) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        player.getPersistentDataContainer().set(keyFor(key), PersistentDataType.STRING, value);
    }

    public double add(Player player, String key, double delta) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        double next = parse(get(player, key).orElse(null)) + delta;
        set(player, key, format(next));
        return next;
    }

    public void remove(Player player, String key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        player.getPersistentDataContainer().remove(keyFor(key));
    }

    public boolean has(Player player, String key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        return player.getPersistentDataContainer().has(keyFor(key), PersistentDataType.STRING);
    }

    NamespacedKey keyFor(String key) {
        return keys.computeIfAbsent(key, name -> new NamespacedKey(plugin, sanitize(name)));
    }

    private static double parse(@org.jspecify.annotations.Nullable String raw) {
        if (raw == null) {
            return 0.0;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException notNumeric) {
            return 0.0;
        }
    }

    private static String format(double value) {
        if (Double.isFinite(value) && value == Math.floor(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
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
