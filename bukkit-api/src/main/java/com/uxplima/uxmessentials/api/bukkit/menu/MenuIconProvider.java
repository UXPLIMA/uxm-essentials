package com.uxplima.uxmessentials.api.bukkit.menu;

import java.util.Optional;

import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;

@FunctionalInterface
@NullMarked
public interface MenuIconProvider {

    Optional<ItemStack> icon(String materialSpec, MenuView view);
}
