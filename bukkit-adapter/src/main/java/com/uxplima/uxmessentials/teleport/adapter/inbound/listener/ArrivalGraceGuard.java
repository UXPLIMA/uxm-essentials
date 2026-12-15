package com.uxplima.uxmessentials.teleport.adapter.inbound.listener;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.ArrivalGrace;
import com.uxplima.uxmessentials.teleport.domain.ArrivalGraceSettings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ArrivalGraceGuard implements ArrivalGrace, Listener {

    private static final int RESISTANCE_AMPLIFIER = 4;
    private static final int SLOW_FALLING_AMPLIFIER = 0;

    private final Server server;
    private final Scheduler scheduler;
    private final Supplier<ArrivalGraceSettings> settings;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Long> shieldedUntil = new ConcurrentHashMap<>();

    public ArrivalGraceGuard(Server server, Scheduler scheduler, Supplier<ArrivalGraceSettings> settings, Clock clock) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void applyOnArrival(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        ArrivalGraceSettings grace = settings.get();
        if (!grace.enabled()) {
            return;
        }
        scheduler.onEntity(who, () -> shield(who.uuid(), grace));
    }

    private void shield(UUID who, ArrivalGraceSettings grace) {
        Player player = server.getPlayer(who);
        if (player == null || !player.isOnline()) {
            return;
        }
        if (grace.resistance()) {
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.RESISTANCE, grace.durationTicks(), RESISTANCE_AMPLIFIER));
        }
        if (grace.slowFalling()) {
            player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SLOW_FALLING, grace.durationTicks(), SLOW_FALLING_AMPLIFIER));
        }
        if (grace.blockFallDamage()) {
            shieldedUntil.put(who, clock.millis() + grace.seconds() * 1000L);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() != DamageCause.FALL) {
            return;
        }
        if (event.getEntity() instanceof Player player && shieldsFallDamage(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    public boolean shieldsFallDamage(UUID who) {
        Long until = shieldedUntil.get(who);
        if (until == null) {
            return false;
        }
        if (clock.millis() >= until) {
            shieldedUntil.remove(who);
            return false;
        }
        return true;
    }

    public void clear() {
        shieldedUntil.clear();
    }
}
