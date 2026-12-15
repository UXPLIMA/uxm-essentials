package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerTrades {

    private VillagerTrades() {}

    public static void restockAll(Villager villager) {
        Objects.requireNonNull(villager, "villager");
        List<MerchantRecipe> recipes = villager.getRecipes();
        if (recipes.isEmpty()) {
            return;
        }
        List<MerchantRecipe> reset = new ArrayList<>(recipes.size());
        for (MerchantRecipe recipe : recipes) {
            recipe.setUses(0);
            reset.add(recipe);
        }
        villager.setRecipes(reset);
    }

    public static void restock(MerchantRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        recipe.setUses(0);
    }
}
