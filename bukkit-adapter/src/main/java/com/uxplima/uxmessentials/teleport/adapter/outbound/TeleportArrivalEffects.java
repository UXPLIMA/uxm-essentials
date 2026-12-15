package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRegistryKeys;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.ArrivalEffect;
import com.uxplima.uxmessentials.teleport.application.TeleportSettings;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TeleportArrivalEffects {

    private final Server server;
    private final TeleportSettings settings;
    private final Scheduler scheduler;

    public TeleportArrivalEffects(Server server, TeleportSettings settings, Scheduler scheduler) {
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void arrived(PlayerRef who, TeleportKind kind) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        ArrivalEffect effect = settings.arrivalEffect(kind);
        if (!effect.enabled()) {
            return;
        }
        @Nullable Player player = server.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        scheduler.onEntity(who, () -> play(player, effect));
    }

    private void play(Player player, ArrivalEffect effect) {
        @Nullable Location at = player.getLocation();
        if (at == null) {
            return;
        }
        if (effect.hasSound()) {
            @Nullable Sound sound = resolveSound(effect.sound());
            if (sound != null) {
                player.playSound(at, sound, (float) effect.soundVolume(), (float) effect.soundPitch());
            }
        }
        if (effect.hasParticle()) {
            double spread = effect.particleSpread();
            BukkitRegistryKeys.readParticle(effect.particle(), at)
                    .ifPresent(read -> player.getWorld()
                            .spawnParticle(
                                    read.particle(),
                                    at,
                                    Math.max(0, effect.particleCount()),
                                    spread,
                                    spread,
                                    spread,
                                    read.data()));
        }
    }

    static @Nullable Sound resolveSound(String name) {
        return BukkitRegistryKeys.resolveSound(name);
    }

    static @Nullable Particle resolveParticle(String name) {
        return BukkitRegistryKeys.resolveParticle(name);
    }
}
