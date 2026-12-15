package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.item.PdcFlag;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerBucketItem {

    private static final Material MATERIAL = Material.VILLAGER_SPAWN_EGG;

    private static final int MIN_LEVEL = 1;

    private static final int MAX_LEVEL = 5;

    private static final NamespacedKey MARKER = key("villager_bucket");
    private static final NamespacedKey PROFESSION = key("villager_bucket_profession");
    private static final NamespacedKey TYPE = key("villager_bucket_type");
    private static final NamespacedKey LEVEL = key("villager_bucket_level");
    private static final NamespacedKey RECIPES = key("villager_bucket_recipes");

    public boolean isBucket(ItemStack item) {
        Objects.requireNonNull(item, "item");
        return item.getType() == MATERIAL && PdcFlag.get(item.getPersistentDataContainer(), MARKER);
    }

    public ItemStack capture(Villager villager, Component name) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(name, "name");
        String profession = villager.getProfession().key().asString();
        String type = villager.getVillagerType().key().asString();
        int level = villager.getVillagerLevel();
        byte[] recipes = VillagerRecipeCodec.encode(villager.getRecipes());
        return ItemBuilder.of(MATERIAL)
                .name(name)
                .editPersistentData(pdc -> {
                    PdcFlag.set(pdc, MARKER, true);
                    Pdc.set(pdc, PROFESSION, PersistentDataType.STRING, profession);
                    Pdc.set(pdc, TYPE, PersistentDataType.STRING, type);
                    Pdc.set(pdc, LEVEL, PersistentDataType.INTEGER, level);
                    Pdc.set(pdc, RECIPES, PersistentDataType.BYTE_ARRAY, recipes);
                })
                .build();
    }

    public void restore(Villager villager, ItemStack item) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(item, "item");
        Pdc.PdcReader pdc = Pdc.read(item);
        pdc.get(PROFESSION, PersistentDataType.STRING)
                .flatMap(VillagerBucketItem::profession)
                .ifPresent(villager::setProfession);
        pdc.get(TYPE, PersistentDataType.STRING)
                .flatMap(VillagerBucketItem::type)
                .ifPresent(villager::setVillagerType);
        int level = pdc.getOrDefault(LEVEL, PersistentDataType.INTEGER, MIN_LEVEL);
        villager.setVillagerLevel(Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level)));
        pdc.get(RECIPES, PersistentDataType.BYTE_ARRAY)
                .map(VillagerRecipeCodec::decode)
                .ifPresent(villager::setRecipes);
    }

    private static Optional<Villager.Profession> profession(String storedKey) {
        NamespacedKey key = NamespacedKey.fromString(storedKey);
        return key == null ? Optional.empty() : Optional.ofNullable(Registry.VILLAGER_PROFESSION.get(key));
    }

    private static Optional<Villager.Type> type(String storedKey) {
        NamespacedKey key = NamespacedKey.fromString(storedKey);
        return key == null ? Optional.empty() : Optional.ofNullable(Registry.VILLAGER_TYPE.get(key));
    }

    private static NamespacedKey key(String value) {
        return Objects.requireNonNull(NamespacedKey.fromString("uxmessentials:" + value), value + " key");
    }
}
