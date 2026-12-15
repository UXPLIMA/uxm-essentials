package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.uxmlib.item.Pdc;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerRecipeStore {

    private static final NamespacedKey RECIPES = Objects.requireNonNull(
            NamespacedKey.fromString("uxmessentials:villagers_recipes"), "villagers_recipes key");

    public boolean hasCustomRecipes(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        return Pdc.has(villager.getPersistentDataContainer(), RECIPES, PersistentDataType.BYTE_ARRAY);
    }

    public Optional<List<MerchantRecipe>> load(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        return Pdc.get(villager.getPersistentDataContainer(), RECIPES, PersistentDataType.BYTE_ARRAY)
                .map(VillagerRecipeCodec::decode);
    }

    public void store(Villager villager, List<MerchantRecipe> recipes) {
        Objects.requireNonNull(villager, "villager");
        Objects.requireNonNull(recipes, "recipes");
        Pdc.set(
                villager.getPersistentDataContainer(),
                RECIPES,
                PersistentDataType.BYTE_ARRAY,
                VillagerRecipeCodec.encode(recipes));
    }

    public void apply(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        load(villager).ifPresent(villager::setRecipes);
    }
}
