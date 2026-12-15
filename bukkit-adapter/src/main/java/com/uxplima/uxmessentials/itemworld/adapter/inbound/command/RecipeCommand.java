package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.RecipeGridMenu;
import com.uxplima.uxmessentials.itemworld.adapter.outbound.BukkitItemResolver;
import com.uxplima.uxmessentials.itemworld.domain.ItemQuery;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class RecipeCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.RECIPE_USE;
    private static final int GRID_CELLS = 9;

    private final @Nullable RecipeGridMenu gridView;

    public RecipeCommand(ItemworldServices services) {
        this(services, null);
    }

    public RecipeCommand(ItemworldServices services, @Nullable RecipeGridMenu gridView) {
        super(services, "recipe", SubFeatureGroup.ITEM_UTILS, "Show an item's crafting recipe.");
        this.gridView = gridView;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .executes(ctx -> run(ctx, Optional.empty()))
                .then(Commands.argument("item", Args.token())
                        .executes(ctx -> run(ctx, Optional.of(StringArgumentType.getString(ctx, "item")))))
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return gridView == null ? Optional.empty() : Optional.of(ctx -> runGui(ctx, Optional.empty()));
    }

    private int run(CommandContext<CommandSourceStack> ctx, Optional<String> named) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Optional<Material> material = named.isPresent() ? namedItem(ctx, named.get()) : heldMaterial(ctx);
        material.ifPresent(found -> report(ctx, found));
        return Command.SINGLE_SUCCESS;
    }

    private int runGui(CommandContext<CommandSourceStack> ctx, Optional<String> named) {
        RecipeGridMenu view = gridView;
        if (view == null) {
            return run(ctx, named);
        }
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        Optional<Material> material = named.isPresent() ? namedItem(ctx, named.get()) : heldMaterial(ctx);
        material.ifPresent(found -> openGrid(view, player, found));
        return Command.SINGLE_SUCCESS;
    }

    private void openGrid(RecipeGridMenu view, Player player, Material material) {
        Optional<Recipe> crafting = firstCraftingRecipe(material);
        if (crafting.isEmpty()) {
            view.openEmpty(player);
            return;
        }
        view.open(player, gridCells(crafting.get()), material);
    }

    private Optional<Material> namedItem(CommandContext<CommandSourceStack> ctx, String raw) {
        Optional<Material> material = ItemQuery.parse(raw).flatMap(BukkitItemResolver::material);
        if (material.isEmpty()) {
            reply(ctx, ItemworldMessageKey.UNKNOWN_ITEM, Map.of("item", raw));
        }
        return material;
    }

    private Optional<Material> heldMaterial(CommandContext<CommandSourceStack> ctx) {
        Player player = player(ctx);
        if (player == null) {
            return Optional.empty();
        }
        return heldItem(ctx, player).map(ItemStack::getType);
    }

    private void report(CommandContext<CommandSourceStack> ctx, Material material) {
        String item = material.getKey().toString();
        Optional<Recipe> crafting = firstCraftingRecipe(material);
        if (crafting.isEmpty()) {
            reply(ctx, ItemworldMessageKey.RECIPE_NONE, Map.of("item", item));
            return;
        }
        Recipe recipe = crafting.get();
        if (recipe instanceof ShapedRecipe shaped) {
            reply(ctx, ItemworldMessageKey.RECIPE_SHAPED, Map.of("item", item, "grid", grid(shaped)));
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            reply(
                    ctx,
                    ItemworldMessageKey.RECIPE_SHAPELESS,
                    Map.of("item", item, "ingredients", ingredients(shapeless)));
        }
    }

    private static Optional<Recipe> firstCraftingRecipe(Material material) {
        return Bukkit.getServer().getRecipesFor(new ItemStack(material)).stream()
                .filter(recipe -> recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)
                .findFirst();
    }

    private static List<@Nullable Material> gridCells(Recipe recipe) {
        List<@Nullable Material> cells = new ArrayList<>(GRID_CELLS);
        for (int i = 0; i < GRID_CELLS; i++) {
            cells.add(null);
        }
        if (recipe instanceof ShapedRecipe shaped) {
            fillShaped(cells, shaped);
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            fillShapeless(cells, shapeless);
        }
        return cells;
    }

    private static void fillShaped(List<@Nullable Material> cells, ShapedRecipe recipe) {
        Map<Character, RecipeChoice> choices = recipe.getChoiceMap();
        String[] shape = recipe.getShape();
        for (int row = 0; row < shape.length && row < 3; row++) {
            String line = shape[row];
            for (int col = 0; col < line.length() && col < 3; col++) {
                cells.set(row * 3 + col, choiceMaterial(choices.get(line.charAt(col))));
            }
        }
    }

    private static void fillShapeless(List<@Nullable Material> cells, ShapelessRecipe recipe) {
        List<RecipeChoice> choices = recipe.getChoiceList();
        for (int i = 0; i < choices.size() && i < GRID_CELLS; i++) {
            cells.set(i, choiceMaterial(choices.get(i)));
        }
    }

    private static String grid(ShapedRecipe recipe) {
        Map<Character, RecipeChoice> choices = recipe.getChoiceMap();
        return java.util.Arrays.stream(recipe.getShape())
                .map(row -> renderRow(row, choices))
                .collect(Collectors.joining(" / "));
    }

    private static String renderRow(String row, Map<Character, RecipeChoice> choices) {
        return row.chars().mapToObj(c -> choiceName(choices.get((char) c))).collect(Collectors.joining(", "));
    }

    private static String ingredients(ShapelessRecipe recipe) {
        return recipe.getChoiceList().stream().map(RecipeCommand::choiceName).collect(Collectors.joining(", "));
    }

    private static String choiceName(@Nullable RecipeChoice choice) {
        Material material = choiceMaterial(choice);
        return material == null
                ? Material.AIR.getKey().getKey()
                : material.getKey().getKey();
    }

    private static @Nullable Material choiceMaterial(@Nullable RecipeChoice choice) {
        if (choice instanceof RecipeChoice.MaterialChoice materials
                && !materials.getChoices().isEmpty()) {
            return materials.getChoices().get(0);
        }
        if (choice instanceof RecipeChoice.ExactChoice exact
                && !exact.getChoices().isEmpty()) {
            return exact.getChoices().get(0).getType();
        }
        return null;
    }
}
