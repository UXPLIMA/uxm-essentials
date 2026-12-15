package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PdcVillagerFlags {

    private static final NamespacedKey RESTOCK_AT = key("villagers_restock");
    private static final NamespacedKey DISABLED = key("villagers_disabled");
    private static final NamespacedKey PROTECTED = key("villagers_protected");
    private static final NamespacedKey FOLLOW_OWNER = key("villagers_follow");

    public Instant lastRestock(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        long millis = Pdc.getOrDefault(villager.getPersistentDataContainer(), RESTOCK_AT, PersistentDataType.LONG, 0L);
        return Instant.ofEpochMilli(millis);
    }

    public void stampRestock(Villager villager, Instant when) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(when, "when");
        Pdc.set(villager.getPersistentDataContainer(), RESTOCK_AT, PersistentDataType.LONG, when.toEpochMilli());
    }

    public boolean tradesDisabled(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        return PdcFlag.getOrDefault(villager.getPersistentDataContainer(), DISABLED, false);
    }

    public void setTradesDisabled(Villager villager, boolean disabled) {
        Objects.requireNonNull(villager, "villager");
        PdcFlag.set(villager.getPersistentDataContainer(), DISABLED, disabled);
    }

    public boolean isProtected(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        return PdcFlag.getOrDefault(villager.getPersistentDataContainer(), PROTECTED, false);
    }

    public void setProtected(Villager villager, boolean protectedMark) {
        Objects.requireNonNull(villager, "villager");
        PdcFlag.set(villager.getPersistentDataContainer(), PROTECTED, protectedMark);
    }

    public @Nullable UUID followOwner(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        return Pdc.get(villager.getPersistentDataContainer(), FOLLOW_OWNER, PersistentDataType.STRING)
                .map(PdcVillagerFlags::parseOwner)
                .orElse(null);
    }

    public void setFollowOwner(Villager villager, UUID owner) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(owner, "owner");
        Pdc.set(villager.getPersistentDataContainer(), FOLLOW_OWNER, PersistentDataType.STRING, owner.toString());
    }

    public void clearFollowOwner(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        villager.getPersistentDataContainer().remove(FOLLOW_OWNER);
    }

    private static @Nullable UUID parseOwner(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    private static NamespacedKey key(String value) {
        return Objects.requireNonNull(NamespacedKey.fromString("uxmessentials:" + value), value + " key");
    }
}
