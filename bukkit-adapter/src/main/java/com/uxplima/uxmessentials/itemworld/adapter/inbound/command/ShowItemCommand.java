package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ShowItemCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.SHOWITEM_USE;

    public ShowItemCommand(ItemworldServices services) {
        super(services, "showitem", SubFeatureGroup.ITEM_UTILS, "Broadcast the held item to chat.");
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
        heldItem(ctx, player).ifPresent(hand -> broadcast(ctx, player, hand));
        return Command.SINGLE_SUCCESS;
    }

    private void broadcast(CommandContext<CommandSourceStack> ctx, Player player, ItemStack hand) {
        Map<String, String> placeholders = Map.of(
                "player",
                player.getName(),
                "item",
                hand.getType().getKey().toString(),
                "amount",
                String.valueOf(hand.getAmount()));
        services.kernel().scheduler().onGlobal(() -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                PlayerRef who = BukkitRefs.toRef(viewer);
                services.kernel()
                        .messageSink()
                        .deliver(
                                who,
                                services.kernel()
                                        .messages()
                                        .resolve(who, ItemworldMessageKey.SHOWITEM_BROADCAST, placeholders));
            }
        });
        reply(ctx, ItemworldMessageKey.SHOWITEM_SHOWN);
    }
}
