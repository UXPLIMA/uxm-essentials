package com.uxplima.uxmessentials.holograms.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.holograms.adapter.outbound.DamageIndicatorConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DamageIndicatorListener implements Listener {

    private final DamageIndicatorConfig config;
    private final Scheduler scheduler;
    private final com.uxplima.uxmlib.scheduler.Scheduler frames;
    private final HologramPackets packets;

    public DamageIndicatorListener(
            DamageIndicatorConfig config,
            Scheduler scheduler,
            com.uxplima.uxmlib.scheduler.Scheduler frames,
            HologramPackets packets) {
        this.config = Objects.requireNonNull(config, "config");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.frames = Objects.requireNonNull(frames, "frames");
        this.packets = Objects.requireNonNull(packets, "packets");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        double amount = event.getFinalDamage();
        Entity victim = event.getEntity();
        if (amount <= 0 || !shouldShow(victim)) {
            return;
        }
        DamageIndicatorConfig.Kind kind =
                isCriticalHit(event.getDamager()) ? DamageIndicatorConfig.Kind.CRIT : DamageIndicatorConfig.Kind.DAMAGE;
        spawn(victim, config.format(amount, kind));
    }

    @EventHandler(ignoreCancelled = true)
    public void onHeal(EntityRegainHealthEvent event) {
        if (!config.showHeal()) {
            return;
        }
        double amount = event.getAmount();
        Entity victim = event.getEntity();
        if (amount <= 0 || !shouldShow(victim)) {
            return;
        }
        spawn(victim, config.format(amount, DamageIndicatorConfig.Kind.HEAL));
    }

    private boolean shouldShow(Entity entity) {
        if (entity instanceof Player) {
            return config.showForPlayers();
        }
        return entity instanceof LivingEntity && config.showForMobs();
    }

    private static boolean isCriticalHit(Entity damager) {
        return damager instanceof Player attacker
                && attacker.getFallDistance() > 0.0f
                && attacker.getVehicle() == null
                && !attacker.isSprinting();
    }

    private void spawn(Entity victim, String source) {
        Component text = StyledText.render(source);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location at = victim.getLocation()
                .add(random.nextDouble(-0.3, 0.3), victim.getHeight() + 0.4, random.nextDouble(-0.3, 0.3));
        PacketHologram indicator = PacketHologram.show(
                packets,
                frames,
                at,
                HologramAppearance.defaults()
                        .withBillboard(Display.Billboard.CENTER)
                        .withSeeThrough(true),
                viewer -> List.of(text));
        Position pos = BukkitRefs.toPosition(at);
        scheduler.asyncAfter(
                Duration.ofMillis(config.durationTicks() * 50L), () -> scheduler.onRegion(pos, indicator::remove));
    }
}
