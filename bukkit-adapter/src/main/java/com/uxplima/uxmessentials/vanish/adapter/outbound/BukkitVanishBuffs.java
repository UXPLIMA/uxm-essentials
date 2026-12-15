package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishBuffs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitVanishBuffs implements VanishBuffs {

    private static final int INFINITE_TICKS = -1;

    private final Server server;
    private final Scheduler scheduler;
    private final boolean nightVision;
    private final boolean allowFlight;

    public BukkitVanishBuffs(Server server, Scheduler scheduler, boolean nightVision, boolean allowFlight) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.nightVision = nightVision;
        this.allowFlight = allowFlight;
    }

    @Override
    public void apply(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.onEntity(who, () -> onLive(who, this::grant));
    }

    @Override
    public void clear(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.onEntity(who, () -> onLive(who, this::revoke));
    }

    private void grant(Player player) {
        if (nightVision) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, INFINITE_TICKS, 0, false, false));
        }
        if (allowFlight) {
            player.setAllowFlight(true);
        }
    }

    @Override
    public void settle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        scheduler.onEntity(who, () -> onLive(who, BukkitVanishBuffs::takeBackNightVision));
    }

    private void revoke(Player player) {
        takeBackNightVision(player);
        if (allowFlight && !fliesByGameMode(player)) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
    }

    private static void takeBackNightVision(Player player) {
        PotionEffect held = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (held != null
                && held.isInfinite()
                && held.getAmplifier() == 0
                && !held.isAmbient()
                && !held.hasParticles()
                && !held.hasIcon()) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    private static boolean fliesByGameMode(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
    }

    private void onLive(PlayerRef who, java.util.function.Consumer<Player> action) {
        Player player = server.getPlayer(who.uuid());
        if (player != null && player.isOnline()) {
            action.accept(player);
        }
    }
}
