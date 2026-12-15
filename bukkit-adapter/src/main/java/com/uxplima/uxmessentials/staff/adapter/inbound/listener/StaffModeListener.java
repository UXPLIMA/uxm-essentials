package com.uxplima.uxmessentials.staff.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.StaffGadgetItems;
import com.uxplima.uxmessentials.staff.adapter.StaffServices;
import com.uxplima.uxmessentials.staff.adapter.outbound.StaffFollowService;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffModeListener implements Listener {

    private final StaffServices services;
    private final StaffGadgetItems gadgetItems;
    private final StaffFollowService followService;
    private final StaffGadgetActions actions;

    public StaffModeListener(
            StaffServices services,
            StaffGadgetItems gadgetItems,
            StaffFollowService followService,
            StaffGadgetActions actions) {
        this.services = Objects.requireNonNull(services, "services");
        this.gadgetItems = Objects.requireNonNull(gadgetItems, "gadgetItems");
        this.followService = Objects.requireNonNull(followService, "followService");
        this.actions = Objects.requireNonNull(actions, "actions");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!isUse(event.getAction()) || event.getHand() == null) {
            return;
        }
        ItemStack hand = event.getItem();
        var gadget = gadgetItems.gadgetOf(hand);
        if (gadget.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        actions.onAir(gadget.get(), player, BukkitRefs.toRef(player));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        ItemStack hand = event.getPlayer().getInventory().getItem(event.getHand());
        var gadget = gadgetItems.gadgetOf(hand);
        if (gadget.isEmpty() || !(event.getRightClicked() instanceof Player target)) {
            return;
        }
        event.setCancelled(true);
        Player actor = event.getPlayer();
        actions.onPlayer(gadget.get(), actor, BukkitRefs.toRef(actor), target, BukkitRefs.toRef(target));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (gadgetItems.isGadget(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (gadgetItems.isGadget(event.getCurrentItem()) || gadgetItems.isGadget(event.getCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (gadgetItems.isGadget(event.getMainHandItem()) || gadgetItems.isGadget(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        followService.stop(player.getUniqueId());
        PlayerRef who = BukkitRefs.toRef(player);
        if (services.store().isActive(who)) {
            services.exit().exit(who);
        }
    }

    private static boolean isUse(Action action) {
        return action == Action.LEFT_CLICK_AIR
                || action == Action.LEFT_CLICK_BLOCK
                || action == Action.RIGHT_CLICK_AIR
                || action == Action.RIGHT_CLICK_BLOCK;
    }
}
