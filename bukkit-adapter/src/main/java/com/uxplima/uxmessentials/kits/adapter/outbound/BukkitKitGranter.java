package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.kits.adapter.inbound.event.KitClaimEvent;
import com.uxplima.uxmessentials.kits.adapter.inbound.event.KitPreClaimEvent;
import com.uxplima.uxmessentials.kits.application.port.KitGranter;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitKitGranter implements KitGranter {

    private final Logger log;

    public BukkitKitGranter(Logger log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean preGrant(PlayerRef recipient, KitDefinition kit) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(kit, "kit");
        Player player = Bukkit.getPlayer(recipient.uuid());
        if (player == null) {
            return true;
        }
        KitPreClaimEvent event = new KitPreClaimEvent(player, kit);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Override
    public boolean hasRoomFor(PlayerRef recipient, KitDefinition kit) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(kit, "kit");
        Player player = Bukkit.getPlayer(recipient.uuid());
        if (player == null) {
            return true;
        }
        return countFreeMainSlots(player) >= kit.items().size();
    }

    @Override
    public Grant grant(PlayerRef recipient, KitDefinition kit) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(kit, "kit");
        Player player = Bukkit.getPlayer(recipient.uuid());
        if (player == null) {
            return Grant.complete();
        }
        UnaryOperator<String> placeholders = KitItemPlaceholders.bridgeFor(recipient.uuid(), kit.parsePlaceholders());
        boolean fit = true;
        for (KitItem item : kit.items()) {
            fit &= give(player, item, kit.autoEquip(), placeholders);
        }

        KitClaimEvent claimEvent = new KitClaimEvent(player, kit);
        Bukkit.getPluginManager().callEvent(claimEvent);

        return fit ? Grant.complete() : Grant.overflowed();
    }

    private int countFreeMainSlots(Player player) {
        org.bukkit.inventory.PlayerInventory inv = player.getInventory();
        int free = 0;
        for (int slot = 0; slot < 36; slot++) {
            if (isEmpty(inv.getItem(slot))) {
                free++;
            }
        }
        return free;
    }

    private boolean give(Player player, KitItem item, boolean autoEquip, UnaryOperator<String> placeholders) {
        ItemStack stack = decode(item);
        if (stack == null) {
            return true;
        }
        KitItemPlaceholders.apply(stack, placeholders);

        int maxStackSize = stack.getMaxStackSize();
        int amount = stack.getAmount();
        boolean hasOversizedPermission = player.hasPermission(ContentPermissions.OVERSIZEDSTACKS);

        if (item.slot().isPresent()) {
            int targetSlot = item.slot().get();
            org.bukkit.inventory.PlayerInventory inv = player.getInventory();
            if (targetSlot >= 0 && targetSlot < inv.getSize()) {
                ItemStack currentItem = inv.getItem(targetSlot);
                if (isEmpty(currentItem)) {
                    if (amount > maxStackSize && !hasOversizedPermission) {
                        ItemStack slotStack = stack.clone();
                        slotStack.setAmount(maxStackSize);
                        inv.setItem(targetSlot, slotStack);

                        ItemStack remainingStack = stack.clone();
                        remainingStack.setAmount(amount - maxStackSize);
                        Map<Integer, ItemStack> overflow = inv.addItem(remainingStack);
                        if (overflow.isEmpty()) {
                            return true;
                        }
                        overflow.values()
                                .forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
                        return false;
                    } else {
                        inv.setItem(targetSlot, stack);
                        return true;
                    }
                }
            }
        }

        if (autoEquip) {
            org.bukkit.inventory.EquipmentSlot slot = getEquipmentSlot(stack.getType());
            if (slot != null) {
                org.bukkit.inventory.PlayerInventory inv = player.getInventory();
                switch (slot) {
                    case HEAD -> {
                        if (isEmpty(inv.getHelmet())) {
                            inv.setHelmet(stack);
                            return true;
                        }
                    }
                    case CHEST -> {
                        if (isEmpty(inv.getChestplate())) {
                            inv.setChestplate(stack);
                            return true;
                        }
                    }
                    case LEGS -> {
                        if (isEmpty(inv.getLeggings())) {
                            inv.setLeggings(stack);
                            return true;
                        }
                    }
                    case FEET -> {
                        if (isEmpty(inv.getBoots())) {
                            inv.setBoots(stack);
                            return true;
                        }
                    }
                    case OFF_HAND -> {
                        if (isEmpty(inv.getItemInOffHand())) {
                            inv.setItemInOffHand(stack);
                            return true;
                        }
                    }
                    default -> {}
                }
            }
        }

        org.bukkit.inventory.PlayerInventory inv = player.getInventory();
        if (hasOversizedPermission) {
            int firstEmpty = -1;
            for (int i = 0; i < 36; i++) {
                if (isEmpty(inv.getItem(i))) {
                    firstEmpty = i;
                    break;
                }
            }
            if (firstEmpty != -1) {
                inv.setItem(firstEmpty, stack);
                return true;
            } else {
                player.getWorld().dropItemNaturally(player.getLocation(), stack);
                return false;
            }
        } else {
            Map<Integer, ItemStack> overflow = inv.addItem(stack);
            if (overflow.isEmpty()) {
                return true;
            }
            overflow.values().forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
            return false;
        }
    }

    private @org.jspecify.annotations.Nullable EquipmentSlot getEquipmentSlot(org.bukkit.Material material) {
        try {
            EquipmentSlot slot = material.getEquipmentSlot();
            if (slot != null) {
                return slot;
            }
        } catch (RuntimeException | LinkageError ignored) {
            // ignored
        }
        String name = material.name();
        if (name.endsWith("_HELMET") || name.endsWith("_CAP")) {
            return org.bukkit.inventory.EquipmentSlot.HEAD;
        }
        if (name.endsWith("_CHESTPLATE") || name.endsWith("_PLATE") || name.equals("ELYTRA")) {
            return org.bukkit.inventory.EquipmentSlot.CHEST;
        }
        if (name.endsWith("_LEGGINGS") || name.endsWith("_PANTS")) {
            return org.bukkit.inventory.EquipmentSlot.LEGS;
        }
        if (name.endsWith("_BOOTS")) {
            return org.bukkit.inventory.EquipmentSlot.FEET;
        }
        if (name.equals("SHIELD") || name.equals("TOTEM_OF_UNDYING")) {
            return org.bukkit.inventory.EquipmentSlot.OFF_HAND;
        }
        return null;
    }

    private boolean isEmpty(@org.jspecify.annotations.Nullable ItemStack stack) {
        return stack == null || stack.getType() == org.bukkit.Material.AIR;
    }

    private @org.jspecify.annotations.Nullable ItemStack decode(KitItem item) {
        try {
            return KitItemCodec.decode(item);
        } catch (IllegalArgumentException malformed) {
            log.warn("skipping unreadable kit item payload: " + malformed.getMessage());
            return null;
        }
    }
}
