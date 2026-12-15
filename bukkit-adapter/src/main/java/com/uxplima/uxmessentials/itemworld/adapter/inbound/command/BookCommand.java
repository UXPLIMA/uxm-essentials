package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BookCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.BOOK_USE;

    public BookCommand(ItemworldServices services) {
        super(services, "book", SubFeatureGroup.ITEM_UTILS, "Unlock a written book for editing.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() != Material.WRITTEN_BOOK || !(hand.getItemMeta() instanceof BookMeta written)) {
            reply(ctx, ItemworldMessageKey.NOT_A_WRITTEN_BOOK);
            return Command.SINGLE_SUCCESS;
        }
        unlock(ctx, player, written);
        return Command.SINGLE_SUCCESS;
    }

    @SuppressWarnings("deprecation")
    private void unlock(CommandContext<CommandSourceStack> ctx, Player player, BookMeta written) {
        services.kernel().scheduler().onEntity(ref(player), () -> {
            ItemStack writable = new ItemStack(Material.WRITABLE_BOOK);
            BookMeta editable = (BookMeta) writable.getItemMeta();
            editable.setPages(written.getPages());
            writable.setItemMeta(editable);
            player.getInventory().setItemInMainHand(writable);
            reply(ctx, ItemworldMessageKey.BOOK_UNLOCKED);
        });
    }
}
