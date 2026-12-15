package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.economy.adapter.EconomyServices;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.EconomyPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SellCommand extends EconomyCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EconomyPermissions.ECONOMY_SELL;

    public SellCommand(EconomyServices services, Messages messages) {
        super(services, messages);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("sell")
                .requires(Gate.permission(PERMISSION))
                .executes(ctx -> run(ctx, Optional.empty()))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                        .executes(ctx -> run(ctx, Optional.of(IntegerArgumentType.getInteger(ctx, "amount")))))
                .build();
    }

    @Override
    public String description() {
        return "Sell held items at their configured worth.";
    }

    private int run(CommandContext<CommandSourceStack> ctx, Optional<Integer> requested) {
        Player sender = player(ctx);
        if (sender != null) {
            sell(sender, requested);
        }
        return Command.SINGLE_SUCCESS;
    }

    void sell(Player sender, Optional<Integer> requested) {
        ItemStack held = sender.getInventory().getItemInMainHand();
        PlayerRef seller = ref(sender);
        if (held.getType().isAir()) {
            services.notifier().send(seller, EconomyMessageKey.SELL_NO_ITEM_IN_HAND);
            return;
        }
        Material material = held.getType();
        String id = material.name().toLowerCase(Locale.ROOT);
        if (!held.isSimilar(new ItemStack(material))) {
            services.notifier().send(seller, EconomyMessageKey.SELL_NOT_SELLABLE, Map.of("item", id));
            return;
        }
        int amount = Math.min(requested.orElse(held.getAmount()), held.getAmount());
        int taken = SoldItems.take(sender, material, amount);
        if (taken == 0) {
            services.notifier().send(seller, EconomyMessageKey.SELL_NO_ITEM_IN_HAND);
            return;
        }
        services.returnUnsoldItems()
                .sell(
                        seller,
                        Map.of(id, taken),
                        (items, paid) -> services.sellItem()
                                        .sell(seller, id, taken, () -> paid.paid(items))
                                        .sold()
                                ? items
                                : Map.of());
    }
}
