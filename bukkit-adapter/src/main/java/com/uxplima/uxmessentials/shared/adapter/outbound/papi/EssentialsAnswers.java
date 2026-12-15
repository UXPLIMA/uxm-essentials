package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class EssentialsAnswers {

    private final PlaceholderResolver resolver;

    EssentialsAnswers(PlaceholderResolver resolver) {
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    PlaceholderRegistry registry() {
        return new PlaceholderRegistry().fallback(this::answer).relational(this::relational);
    }

    @Nullable String answer(@Nullable OfflinePlayer player, String key) {
        Objects.requireNonNull(key, "key");
        if (player == null || key.isEmpty()) {
            return null;
        }
        return resolver.resolve(refOf(player), isOnline(player.getUniqueId()), key)
                .map(value -> MarkupPass.shown(key, value))
                .orElse(null);
    }

    @Nullable String relational(@Nullable Player viewer, @Nullable Player target, String key) {
        Objects.requireNonNull(key, "key");
        if (viewer == null || target == null || key.isEmpty()) {
            return null;
        }
        return resolver.resolveRelational(refOf(viewer), refOf(target), key)
                .map(value -> MarkupPass.shown(key, value))
                .orElse(null);
    }

    private static PlayerRef refOf(OfflinePlayer player) {
        String name = player.getName();
        return new PlayerRef(
                player.getUniqueId(), name != null ? name : player.getUniqueId().toString());
    }

    private static boolean isOnline(UUID uuid) {
        return Optional.ofNullable(Bukkit.getPlayer(uuid)).isPresent();
    }
}
