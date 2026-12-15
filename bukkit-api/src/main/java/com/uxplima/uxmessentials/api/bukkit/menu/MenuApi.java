package com.uxplima.uxmessentials.api.bukkit.menu;

import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MenuApi {

    void registerAction(String id, Consumer<MenuClick> handler);

    void registerRequirement(String id, BiPredicate<MenuView, Map<String, String>> handler);

    void registerPlaceholder(String id, Function<MenuView, String> handler);

    void registerListSource(String id, Function<MenuView, List<?>> handler);

    void registerIconProvider(MenuIconProvider provider);

    ItemStack buildItem(String material, String name, List<String> lore, Player viewer);
}
