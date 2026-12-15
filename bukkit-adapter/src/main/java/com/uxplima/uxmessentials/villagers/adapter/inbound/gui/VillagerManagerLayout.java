package com.uxplima.uxmessentials.villagers.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import com.uxplima.uxmessentials.villagers.domain.TradeRecipeDraft;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VillagerManagerLayout {

    private static final int DEFAULT_MAX_USES = 999;

    private VillagerManagerLayout() {}

    static List<@Nullable ItemStack> paint(List<MerchantRecipe> recipes, int trades) {
        Objects.requireNonNull(recipes, "recipes");
        List<@Nullable ItemStack> painted = new ArrayList<>(trades * VillagerManagerWindow.SLOTS_PER_TRADE);
        for (int trade = 0; trade < trades; trade++) {
            MerchantRecipe recipe = trade < recipes.size() ? recipes.get(trade) : null;
            List<ItemStack> ingredients = recipe == null ? List.of() : recipe.getIngredients();
            painted.add(copyOf(ingredients.isEmpty() ? null : ingredients.get(0)));
            painted.add(copyOf(ingredients.size() > 1 ? ingredients.get(1) : null));
            painted.add(copyOf(recipe == null ? null : recipe.getResult()));
        }
        return painted;
    }

    static List<MerchantRecipe> readRecipes(List<@Nullable ItemStack> region, List<MerchantRecipe> originals) {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(originals, "originals");
        int trades = region.size() / VillagerManagerWindow.SLOTS_PER_TRADE;
        List<MerchantRecipe> recipes = new ArrayList<>();
        for (int trade = 0; trade < trades; trade++) {
            readTrade(region, trade, originals).ifPresent(recipes::add);
        }
        for (int index = trades; index < originals.size(); index++) {
            recipes.add(originals.get(index));
        }
        return recipes;
    }

    private static Optional<MerchantRecipe> readTrade(
            List<@Nullable ItemStack> region, int trade, List<MerchantRecipe> originals) {
        int first = trade * VillagerManagerWindow.SLOTS_PER_TRADE;
        List<ItemStack> ingredients = ingredientsOf(region.get(first), region.get(first + 1));
        ItemStack sell = region.get(first + 2);
        TradeRecipeDraft draft = new TradeRecipeDraft(ingredients.size(), isPresent(sell));
        if (!draft.isValid() || sell == null) {
            return Optional.empty();
        }
        return Optional.of(buildRecipe(sell, ingredients, template(originals, trade)));
    }

    private static MerchantRecipe buildRecipe(
            ItemStack sell, List<ItemStack> ingredients, @Nullable MerchantRecipe template) {
        int maxUses = template != null ? template.getMaxUses() : DEFAULT_MAX_USES;
        boolean experience = template != null && template.hasExperienceReward();
        MerchantRecipe recipe = new MerchantRecipe(sell.clone(), 0, maxUses, experience);
        if (template != null) {
            recipe.setVillagerExperience(template.getVillagerExperience());
            recipe.setPriceMultiplier(template.getPriceMultiplier());
        }
        List<ItemStack> clones = new ArrayList<>(ingredients.size());
        for (ItemStack ingredient : ingredients) {
            clones.add(ingredient.clone());
        }
        recipe.setIngredients(clones);
        return recipe;
    }

    private static @Nullable MerchantRecipe template(List<MerchantRecipe> originals, int trade) {
        return trade < originals.size() ? originals.get(trade) : null;
    }

    private static List<ItemStack> ingredientsOf(@Nullable ItemStack buyA, @Nullable ItemStack buyB) {
        List<ItemStack> ingredients = new ArrayList<>(TradeRecipeDraft.MAX_INGREDIENTS);
        if (isPresent(buyA)) {
            ingredients.add(buyA);
        }
        if (isPresent(buyB)) {
            ingredients.add(buyB);
        }
        return ingredients;
    }

    private static boolean isPresent(@Nullable ItemStack item) {
        return item != null && !item.getType().isAir();
    }

    private static @Nullable ItemStack copyOf(@Nullable ItemStack stack) {
        return isPresent(stack) ? Objects.requireNonNull(stack).clone() : null;
    }
}
