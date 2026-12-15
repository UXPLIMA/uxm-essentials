package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class RecipeGridMenu {

    public static final String GRID_SPEC_ID = "itemworld-recipe";

    public static final String EMPTY_SPEC_ID = "itemworld-recipe-none";

    private static final String GRID_RESOURCE = "modules/itemworld/gui/itemworld-recipe.conf";
    private static final String EMPTY_RESOURCE = "modules/itemworld/gui/itemworld-recipe-none.conf";

    private static final int GRID_CELLS = 9;

    private final Menus menus;
    private final Messages messages;
    private final Material filler;

    public RecipeGridMenu(Menus menus, Messages messages, Material filler) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.filler = Objects.requireNonNull(filler, "filler");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        for (int cell = 0; cell < GRID_CELLS; cell++) {
            int index = cell;
            MenuText.text(bindings, "recipe_slot" + index + "_material", ctx -> cellMaterial(ctx, index));
            MenuText.markup(bindings, "recipe_slot" + index + "_name", ctx -> cellName(ctx, index));
            MenuText.markup(bindings, "recipe_slot" + index + "_lore", ctx -> cellLore(ctx, index));
        }
        MenuText.text(
                bindings, "recipe_result_material", ctx -> subject(ctx).result().name());
        MenuText.markup(bindings, "recipe_result_name", this::resultName);
        MenuText.markup(
                bindings, "recipe_result_lore", ctx -> resolve(ctx, ItemworldMessageKey.RECIPE_GUI_RESULT_LORE));
        menus.registerSpec(GRID_SPEC_ID, MenuSpecs.loadOrBundled(GRID_RESOURCE, dataFolder, 3, EngineLog.of(log)));
        menus.registerSpec(EMPTY_SPEC_ID, MenuSpecs.loadOrBundled(EMPTY_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer, List<@Nullable Material> grid, Material result) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(result, "result");
        if (Objects.requireNonNull(grid, "grid").size() != GRID_CELLS) {
            throw new IllegalArgumentException("grid must have " + GRID_CELLS + " cells, was " + grid.size());
        }
        menus.open(viewer, GRID_SPEC_ID, new RecipeDisplay(grid, result));
    }

    public void openEmpty(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, EMPTY_SPEC_ID, null);
    }

    private RecipeDisplay subject(MenuContext ctx) {
        return ctx.subject(RecipeDisplay.class);
    }

    private String cellMaterial(MenuContext ctx, int cell) {
        Material material = subject(ctx).cell(cell);
        return material == null || material.isAir() ? filler.name() : material.name();
    }

    private String cellName(MenuContext ctx, int cell) {
        Material material = subject(ctx).cell(cell);
        return material == null || material.isAir() ? resolve(ctx, ItemworldMessageKey.RECIPE_GUI_EMPTY_NAME) : "";
    }

    private String cellLore(MenuContext ctx, int cell) {
        Material material = subject(ctx).cell(cell);
        return material == null || material.isAir() ? "" : resolve(ctx, ItemworldMessageKey.RECIPE_GUI_INGREDIENT_LORE);
    }

    private String resultName(MenuContext ctx) {
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                ItemworldMessageKey.RECIPE_GUI_RESULT_NAME,
                Map.of("recipe_item", subject(ctx).result().getKey().getKey()));
    }

    private String resolve(MenuContext ctx, ItemworldMessageKey key) {
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), key, Map.of());
    }

    public record RecipeDisplay(List<@Nullable Material> cells, Material result) {

        public RecipeDisplay {
            Objects.requireNonNull(result, "result");
            if (Objects.requireNonNull(cells, "cells").size() != GRID_CELLS) {
                throw new IllegalArgumentException("cells must have " + GRID_CELLS + " entries, was " + cells.size());
            }
            cells = java.util.Collections.unmodifiableList(new ArrayList<>(cells));
        }

        public @Nullable Material cell(int index) {
            return cells.get(index);
        }
    }
}
