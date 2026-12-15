package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.EntityTransformEvent.TransformReason;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import com.uxplima.uxmessentials.villagers.domain.VillagerProtectionPolicy;
import com.uxplima.uxmessentials.villagers.domain.VillagerThreat;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VillagerProtectionListener implements Listener {

    private final VillagerProtectionPolicy policy;
    private final PdcVillagerFlags flags;

    public VillagerProtectionListener(VillagerProtectionPolicy policy, PdcVillagerFlags flags) {
        this.policy = Objects.requireNonNull(policy, "policy");
        this.flags = Objects.requireNonNull(flags, "flags");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Villager villager
                && policy.cancels(flags.isProtected(villager), threatOf(event.getCause()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        VillagerThreat threat = threatOf(event.getTransformReason());
        if (threat != null && policy.cancels(flags.isProtected(villager), threat)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Villager villager) {
            applyDespawnGuard(villager);
        }
    }

    public void applyDespawnGuard(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        if (policy.protectsDespawn(flags.isProtected(villager))) {
            villager.setPersistent(true);
        }
    }

    private static VillagerThreat threatOf(DamageCause cause) {
        return cause == DamageCause.LIGHTNING ? VillagerThreat.LIGHTNING : VillagerThreat.DAMAGE;
    }

    private static @Nullable VillagerThreat threatOf(TransformReason reason) {
        return switch (reason) {
            case INFECTION -> VillagerThreat.ZOMBIE_CONVERSION;
            case LIGHTNING -> VillagerThreat.LIGHTNING;
            default -> null;
        };
    }
}
