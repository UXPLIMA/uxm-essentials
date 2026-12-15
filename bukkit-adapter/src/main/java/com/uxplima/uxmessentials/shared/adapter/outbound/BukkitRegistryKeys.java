package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;

import com.uxplima.uxmlib.particle.ParticleOptions;
import org.jspecify.annotations.Nullable;

public final class BukkitRegistryKeys {

    private BukkitRegistryKeys() {}

    public static @Nullable Sound resolveSound(String name) {
        Objects.requireNonNull(name, "name");
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String normalized = trimmed.toLowerCase(Locale.ROOT);
        if (normalized.contains(":") || normalized.contains(".")) {
            @Nullable NamespacedKey key = NamespacedKey.fromString(normalized);
            return key == null ? null : Registry.SOUNDS.get(key);
        }
        @Nullable NamespacedKey key = constantKey(normalized);
        return key == null ? null : Registry.SOUNDS.get(key);
    }

    public static String soundKeyName(String name) {
        Objects.requireNonNull(name, "name");
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":") || normalized.contains(".")) {
            return normalized;
        }
        @Nullable NamespacedKey key = constantKey(normalized);
        return key == null ? normalized : key.value();
    }

    private static @Nullable NamespacedKey constantKey(String flattened) {
        return Registry.SOUNDS
                .keyStream()
                .filter(key -> key.value().replace('.', '_').equals(flattened))
                .findFirst()
                .orElse(null);
    }

    public static Optional<ParticleOptions> readParticle(String written, Location at) {
        String value = written.strip();
        int space = value.indexOf(' ');
        String name = space < 0 ? value : value.substring(0, space);
        String data = space < 0 ? "" : value.substring(space + 1);
        @Nullable Particle particle = resolveParticle(name);
        return particle == null ? Optional.empty() : ParticleOptions.read(particle, data, at);
    }

    public static @Nullable Particle resolveParticle(String name) {
        String normalized = name.toLowerCase(Locale.ROOT).trim();
        if (normalized.isEmpty()) {
            return null;
        }
        @Nullable NamespacedKey key = NamespacedKey.fromString(normalized);
        return key == null ? null : Registry.PARTICLE_TYPE.get(key);
    }
}
