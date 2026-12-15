package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWorldLookup implements WorldLookup {

    @Override
    public Optional<WorldRef> findByName(String name) {
        Objects.requireNonNull(name, "name");
        World world = Bukkit.getWorld(name);
        return world == null ? Optional.empty() : Optional.of(BukkitRefs.toRef(world));
    }

    @Override
    public Optional<WorldRef> findByUid(UUID uid) {
        Objects.requireNonNull(uid, "uid");
        World world = Bukkit.getWorld(uid);
        return world == null ? Optional.empty() : Optional.of(BukkitRefs.toRef(world));
    }

    @Override
    public Optional<WorldRef> findByKey(String key) {
        Objects.requireNonNull(key, "key");
        NamespacedKey parsed = NamespacedKey.fromString(key);
        World world = parsed == null ? null : Bukkit.getWorld(parsed);
        return world == null ? Optional.empty() : Optional.of(BukkitRefs.toRef(world));
    }
}
