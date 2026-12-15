package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;

import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ItemEditView;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.RecipeGridMenu;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ItemworldGroupACommands {

    private ItemworldGroupACommands() {}

    public static List<CommandRegistration> all(
            ItemworldServices services, @Nullable RecipeGridMenu recipeView, @Nullable ItemEditView itemEditView) {
        List<CommandRegistration> commands = new ArrayList<>();
        addItemUtils(commands, services, recipeView, itemEditView);
        addWorkstations(commands, services);
        addCleanup(commands, services);
        return List.copyOf(commands);
    }

    private static void addItemUtils(
            List<CommandRegistration> commands,
            ItemworldServices services,
            @Nullable RecipeGridMenu recipeView,
            @Nullable ItemEditView itemEditView) {
        commands.add(new GiveCommand(services));
        commands.add(new GiveAllCommand(services));
        commands.add(new ItemCommand(services));
        commands.add(new ItemNameCommand(services));
        commands.add(new ItemLoreCommand(services));
        commands.add(new ItemEditCommand(services, itemEditView));
        commands.add(new ItemFlagCommand(services));
        commands.add(new SkullCommand(services));
        commands.add(new FireworkCommand(services));
        commands.add(new PotionCommand(services));
        commands.add(new BookCommand(services));
        commands.add(new MoreCommand(services));
        commands.add(new ItemAmountCommand(services));
        commands.add(new ItemDamageCommand(services));
        commands.add(new RepairCommand(services));
        commands.add(new RepairAllCommand(services));
        commands.add(new EnchantCommand(services));
        commands.add(new HatCommand(services));
        commands.add(new ItemDbCommand(services));
        commands.add(new ShowItemCommand(services));
        commands.add(new RecipeCommand(services, recipeView));
        commands.add(new UnbreakableCommand(services));
        commands.add(new DisenchantCommand(services));
        commands.add(new ItemModelCommand(services));
        commands.add(new EditSignCommand(services));
        commands.add(new ItemInfoCommand(services));
        commands.add(new CopyInvCommand(services));
        commands.add(new EnderCopyCommand(services));
    }

    private static void addWorkstations(List<CommandRegistration> commands, ItemworldServices services) {
        for (Workstation station : Workstation.values()) {
            commands.add(new WorkstationCommand(station, services));
        }
    }

    private static void addCleanup(List<CommandRegistration> commands, ItemworldServices services) {
        commands.add(new DisposalCommand(services));
        commands.add(new CondenseCommand(services));
        commands.add(new EnderClearCommand(services));
    }
}
