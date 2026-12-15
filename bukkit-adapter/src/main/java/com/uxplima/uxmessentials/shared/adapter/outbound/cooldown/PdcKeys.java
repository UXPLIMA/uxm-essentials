package com.uxplima.uxmessentials.shared.adapter.outbound.cooldown;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.ledger.CooldownScope;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PdcKeys {

    private final Plugin plugin;
    private final String prefix;
    private final String namespace;
    private final ConcurrentHashMap<String, NamespacedKey> cache = new ConcurrentHashMap<>();

    PdcKeys(Plugin plugin, String prefix) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.prefix = Objects.requireNonNull(prefix, "prefix");
        this.namespace = new NamespacedKey(plugin, prefix).getNamespace();
    }

    String namespace() {
        return namespace;
    }

    NamespacedKey forName(String name) {
        Objects.requireNonNull(name, "name");
        return cache.computeIfAbsent(name, n -> new NamespacedKey(plugin, prefix + CooldownScope.normalize(n)));
    }
}
