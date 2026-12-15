package com.uxplima.uxmessentials.villagers.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class VillagerManagerHolder {

    private final PlayerRef editor;
    private final Villager villager;
    private final List<MerchantRecipe> originalRecipes;
    private final Position villagerPosition;

    VillagerManagerHolder(
            PlayerRef editor, Villager villager, List<MerchantRecipe> originalRecipes, Position villagerPosition) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.villager = Objects.requireNonNull(villager, "villager");
        this.originalRecipes = List.copyOf(originalRecipes);
        this.villagerPosition = Objects.requireNonNull(villagerPosition, "villagerPosition");
    }

    PlayerRef editor() {
        return editor;
    }

    Villager villager() {
        return villager;
    }

    List<MerchantRecipe> originalRecipes() {
        return originalRecipes;
    }

    Position villagerPosition() {
        return villagerPosition;
    }
}
