package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.OpenerSpec.GiveOnJoin;
import org.jspecify.annotations.Nullable;

public final class MenuOpenerJoinListener implements Listener {

    private static final int MAX_SLOT = 40;

    private final Supplier<List<OpenerSpec>> openers;
    private final OpenerItems openerItems;

    public MenuOpenerJoinListener(Supplier<List<OpenerSpec>> openers, OpenerItems openerItems) {
        this.openers = Objects.requireNonNull(openers, "openers");
        this.openerItems = Objects.requireNonNull(openerItems, "openerItems");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        for (OpenerSpec opener : openers.get()) {
            giveIfDue(player, opener);
        }
    }

    private void giveIfDue(Player player, OpenerSpec opener) {
        GiveOnJoin mode = opener.giveOnJoin();
        if (mode == GiveOnJoin.NEVER) {
            return;
        }
        if (mode == GiveOnJoin.FIRST && openerItems.hasGiven(player, opener.menu())) {
            return;
        }
        give(player, opener);
        if (mode == GiveOnJoin.FIRST) {
            openerItems.markGiven(player, opener.menu());
        }
    }

    private void give(Player player, OpenerSpec opener) {
        ItemStack item = openerItems.build(opener);
        PlayerInventory inventory = player.getInventory();
        int slot = opener.slot();
        if (slot >= 0 && slot <= MAX_SLOT && isEmpty(inventory.getItem(slot))) {
            inventory.setItem(slot, item);
        } else {
            inventory.addItem(item);
        }
    }

    private static boolean isEmpty(@Nullable ItemStack item) {
        return item == null || item.getType().isAir();
    }
}
