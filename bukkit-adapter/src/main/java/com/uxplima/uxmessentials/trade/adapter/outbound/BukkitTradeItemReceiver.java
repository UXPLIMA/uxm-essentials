package com.uxplima.uxmessentials.trade.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeItemReceiver;
import com.uxplima.uxmessentials.vaults.adapter.outbound.VaultItemCodec;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitTradeItemReceiver implements TradeItemReceiver {

    @Override
    public Optional<Receipt> give(PlayerRef owner, VaultContents items) {
        Player live = Bukkit.getPlayer(owner.uuid());
        if (live == null || !live.isOnline()) {
            return Optional.empty();
        }
        ItemStack[] stacks = VaultItemCodec.decodeAll(items);
        List<ItemStack> leftover = new ArrayList<>();
        int given = 0;
        int left = 0;
        for (int slot = 0; slot < stacks.length; slot++) {
            ItemStack stack = stacks[slot];
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            try {
                int before = stack.getAmount();
                int notFitting = 0;
                for (ItemStack extra :
                        live.getInventory().addItem(stack.clone()).values()) {
                    leftover.add(extra);
                    notFitting += extra.getAmount();
                }
                given += before - notFitting;
                left += notFitting;
            } catch (RuntimeException failure) {
                for (int rest = slot; rest < stacks.length; rest++) {
                    ItemStack kept = stacks[rest];
                    if (kept != null && !kept.getType().isAir()) {
                        leftover.add(kept);
                        left += kept.getAmount();
                    }
                }
                break;
            }
        }
        VaultContents rest;
        try {
            rest = VaultItemCodec.encode(leftover.toArray(ItemStack[]::new));
        } catch (RuntimeException unencodable) {
            for (ItemStack extra : leftover) {
                live.getWorld().dropItemNaturally(live.getLocation(), extra);
            }
            return Optional.of(new Receipt(given + left, VaultContents.empty(), 0));
        }
        return Optional.of(new Receipt(given, rest, left));
    }
}
