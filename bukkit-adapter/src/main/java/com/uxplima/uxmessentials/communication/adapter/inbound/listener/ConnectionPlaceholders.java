package com.uxplima.uxmessentials.communication.adapter.inbound.listener;

import java.util.Locale;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.uxmessentials.communication.domain.DeathCause;
import com.uxplima.uxmessentials.communication.domain.PlaceholderBindings;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class ConnectionPlaceholders {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private ConnectionPlaceholders() {}

    static PlaceholderBindings connection(Player player, int onlineCount) {
        return connection(
                player.getName(),
                PLAIN.serialize(player.displayName()),
                onlineCount,
                player.getWorld().getName());
    }

    static PlaceholderBindings connection(String name, String displayName, int onlineCount, String world) {
        return PlaceholderBindings.empty()
                .with("player", StyledText.escape(name))
                .with("displayname", StyledText.escape(displayName))
                .with("count", Integer.toString(onlineCount))
                .with("world", StyledText.escape(world));
    }

    static PlaceholderBindings death(
            Player player, int onlineCount, DeathCause cause, String deathMessage, String killer, String killerWeapon) {
        return withDeath(connection(player, onlineCount), cause, deathMessage, killer, killerWeapon);
    }

    static PlaceholderBindings withDeath(
            PlaceholderBindings connection, DeathCause cause, String deathMessage, String killer, String killerWeapon) {
        return connection
                .with("message", StyledText.escape(deathMessage))
                .with("killer", StyledText.escape(killer))
                .with("killer_weapon", StyledText.escape(killerWeapon))
                .with("cause", cause.name().toLowerCase(Locale.ROOT));
    }
}
