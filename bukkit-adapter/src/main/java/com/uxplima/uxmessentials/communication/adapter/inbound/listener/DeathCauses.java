package com.uxplima.uxmessentials.communication.adapter.inbound.listener;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.communication.domain.DeathCause;
import com.uxplima.uxmlib.text.Text;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class DeathCauses {

    private DeathCauses() {}

    static DeathCause of(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        return classify(victim.getKiller(), victim.getLastDamageCause());
    }

    static DeathCause classify(@Nullable Player killer, @Nullable EntityDamageEvent lastDamage) {
        if (killer != null) {
            return DeathCause.PVP;
        }
        if (lastDamage == null) {
            return DeathCause.OTHER;
        }
        if (lastDamage instanceof EntityDamageByEntityEvent byEntity) {
            Entity damager = byEntity.getDamager();
            if (damager instanceof Projectile) {
                return DeathCause.PROJECTILE;
            }
            if (damager instanceof LivingEntity) {
                return DeathCause.MOB;
            }
        }
        return fromDamageCause(lastDamage.getCause());
    }

    static DeathCause fromDamageCause(EntityDamageEvent.DamageCause cause) {
        return switch (cause) {
            case FALL -> DeathCause.FALL;
            case FIRE, FIRE_TICK, MELTING, CAMPFIRE -> DeathCause.FIRE;
            case LAVA -> DeathCause.LAVA;
            case DROWNING -> DeathCause.DROWNING;
            case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> DeathCause.EXPLOSION;
            case VOID, WORLD_BORDER -> DeathCause.VOID;
            case LIGHTNING -> DeathCause.LIGHTNING;
            case SUFFOCATION, CRAMMING -> DeathCause.SUFFOCATION;
            case STARVATION -> DeathCause.STARVATION;
            case POISON -> DeathCause.POISON;
            case MAGIC -> DeathCause.MAGIC;
            case WITHER -> DeathCause.WITHER;
            case FALLING_BLOCK -> DeathCause.FALLING_BLOCK;
            case THORNS -> DeathCause.THORNS;
            case DRAGON_BREATH -> DeathCause.DRAGON_BREATH;
            case FLY_INTO_WALL -> DeathCause.FLY_INTO_WALL;
            case HOT_FLOOR -> DeathCause.HOT_FLOOR;
            case CONTACT, DRYOUT -> DeathCause.CONTACT;
            case FREEZE -> DeathCause.FREEZE;
            case SONIC_BOOM -> DeathCause.SONIC_BOOM;
            case PROJECTILE -> DeathCause.PROJECTILE;
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK -> DeathCause.MOB;
            default -> DeathCause.OTHER;
        };
    }

    static String weaponName(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return "";
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            Component name = meta.displayName();
            if (name != null) {
                return Text.plain(name);
            }
        }
        return readableMaterial(item.getType());
    }

    static String readableMaterial(Material material) {
        String key = material.name();
        StringBuilder readable = new StringBuilder(key.length());
        boolean startOfWord = true;
        for (int i = 0; i < key.length(); i++) {
            char letter = key.charAt(i);
            if (letter == '_') {
                readable.append(' ');
                startOfWord = true;
            } else if (startOfWord) {
                readable.append(Character.toUpperCase(letter));
                startOfWord = false;
            } else {
                readable.append(Character.toLowerCase(letter));
            }
        }
        return readable.toString();
    }
}
