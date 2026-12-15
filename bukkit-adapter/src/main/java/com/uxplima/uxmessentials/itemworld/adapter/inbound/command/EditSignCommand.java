package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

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
public final class EditSignCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.EDITSIGN_USE;
    private static final int REACH = 8;

    public EditSignCommand(ItemworldServices services) {
        super(services, "editsign", SubFeatureGroup.ITEM_UTILS, "Edit the sign you are looking at.");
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
        open(ctx, player);
        return Command.SINGLE_SUCCESS;
    }

    private void open(CommandContext<CommandSourceStack> ctx, Player player) {
        services.kernel().scheduler().onEntity(ref(player), () -> {
            Block target = player.getTargetBlockExact(REACH);
            if (target == null || !(target.getState() instanceof Sign sign)) {
                reply(ctx, ItemworldMessageKey.EDITSIGN_NOT_A_SIGN);
                return;
            }
            if (!canBuildAt(player, target)) {
                reply(ctx, ItemworldMessageKey.EDITSIGN_NO_ACCESS);
                return;
            }
            Side side = sign.getInteractableSideFor(player);
            player.openSign(sign, side);
            reply(ctx, ItemworldMessageKey.EDITSIGN_OPENED);
        });
    }

    private static boolean canBuildAt(Player player, Block block) {
        BlockBreakEvent probe = new BlockBreakEvent(block, player);
        probe.setDropItems(false);
        player.getServer().getPluginManager().callEvent(probe);
        return !probe.isCancelled();
    }
}
