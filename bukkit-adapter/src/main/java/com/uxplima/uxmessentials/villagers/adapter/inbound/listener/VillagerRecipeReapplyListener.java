package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerRecipeStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerRecipeReapplyListener implements Listener {

    private final VillagerRecipeStore recipeStore;

    public VillagerRecipeReapplyListener(VillagerRecipeStore recipeStore) {
        this.recipeStore = Objects.requireNonNull(recipeStore, "recipeStore");
    }

    @EventHandler
    public void onEntityAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Villager villager && recipeStore.hasCustomRecipes(villager)) {
            recipeStore.apply(villager);
        }
    }
}
