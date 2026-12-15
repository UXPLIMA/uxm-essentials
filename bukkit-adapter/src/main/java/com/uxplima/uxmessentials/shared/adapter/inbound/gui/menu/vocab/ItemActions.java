package com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.vocab;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.item.SerializedItems;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;

public final class ItemActions {

    private ItemActions() {}

    public static void register(MenuBindings bindings, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(log, "log");
        Consumer<MenuActionContext> give = safe("give-item", log, ctx -> giveItem(ctx, log));
        bindings.action("give-item", give);
        bindings.action("give", give);
        bindings.action("take-item", safe("take-item", log, ctx -> takeItem(ctx, log)));
        bindings.action("set-item", safe("set-item", log, ctx -> setItem(ctx, log)));
    }

    private static Consumer<MenuActionContext> safe(String action, Logger log, Consumer<MenuActionContext> body) {
        return ctx -> {
            try {
                body.accept(ctx);
            } catch (RuntimeException failure) {
                log.warn("event=menu_item_action_failed action={} value={}", action, ctx.arg());
            }
        };
    }

    private static void giveItem(MenuActionContext ctx, Logger log) {
        Optional<ItemStack> item = resolveItem(ctx.arg());
        if (item.isEmpty()) {
            log.warn("event=menu_item_skipped action=give-item reason=unresolved_item value={}", ctx.arg());
            return;
        }
        give(ctx.player(), item.get());
    }

    private static void give(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack overflow : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), overflow);
        }
    }

    private static void takeItem(MenuActionContext ctx, Logger log) {
        Optional<ItemArg> parsed = ItemArg.parse(ctx.arg());
        if (parsed.isEmpty()) {
            log.warn("event=menu_item_skipped action=take-item reason=malformed_item value={}", ctx.arg());
            return;
        }
        ItemArg arg = parsed.get();
        Material material = Material.matchMaterial(arg.material());
        if (material == null) {
            log.warn("event=menu_item_skipped action=take-item reason=unknown_material value={}", arg.material());
            return;
        }
        Map<Integer, ItemStack> missing = ctx.player().getInventory().removeItem(new ItemStack(material, arg.amount()));
        if (!missing.isEmpty()) {
            log.warn(
                    "event=menu_item_short action=take-item material={} wanted={} missing={}",
                    material,
                    arg.amount(),
                    missing.values().stream().mapToInt(ItemStack::getAmount).sum());
        }
    }

    private static void setItem(MenuActionContext ctx, Logger log) {
        Optional<SlotItem> parsed = SlotItem.parse(ctx.arg());
        if (parsed.isEmpty()) {
            log.warn("event=menu_item_skipped action=set-item reason=malformed_slot value={}", ctx.arg());
            return;
        }
        SlotItem slotItem = parsed.get();
        Optional<ItemStack> item = resolveItem(slotItem.item());
        if (item.isEmpty()) {
            log.warn("event=menu_item_skipped action=set-item reason=unresolved_item value={}", slotItem.item());
            return;
        }
        Inventory inventory = ctx.player().getInventory();
        if (slotItem.slot() < 0 || slotItem.slot() >= inventory.getSize()) {
            log.warn("event=menu_item_skipped action=set-item reason=slot_out_of_range slot={}", slotItem.slot());
            return;
        }
        inventory.setItem(slotItem.slot(), item.get());
    }

    private static Optional<ItemStack> resolveItem(String token) {
        String trimmed = token.strip();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        if (SerializedItems.isSerialized(trimmed)) {
            try {
                return SerializedItems.decode(trimmed);
            } catch (IllegalArgumentException damaged) {
                return Optional.empty();
            }
        }
        return ItemArg.parse(trimmed).flatMap(arg -> {
            Material material = Material.matchMaterial(arg.material());
            return material == null ? Optional.empty() : Optional.of(new ItemStack(material, arg.amount()));
        });
    }

    public record ItemArg(String material, int amount) {

        public ItemArg {
            Objects.requireNonNull(material, "material");
        }

        public static Optional<ItemArg> parse(String value) {
            Objects.requireNonNull(value, "value");
            String trimmed = value.strip();
            if (trimmed.isEmpty()) {
                return Optional.empty();
            }
            String[] parts = trimmed.split("\\s+", 2);
            if (parts.length == 1) {
                return Optional.of(new ItemArg(parts[0], 1));
            }
            return parseAmount(parts[1].strip()).map(amount -> new ItemArg(parts[0], amount));
        }

        private static Optional<Integer> parseAmount(String token) {
            try {
                int amount = Integer.parseInt(token);
                return amount > 0 ? Optional.of(amount) : Optional.empty();
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
    }

    public record SlotItem(int slot, String item) {

        public SlotItem {
            Objects.requireNonNull(item, "item");
        }

        public static Optional<SlotItem> parse(String value) {
            Objects.requireNonNull(value, "value");
            String trimmed = value.strip();
            String[] parts = trimmed.split("\\s+", 2);
            if (parts.length < 2) {
                return Optional.empty();
            }
            try {
                return Optional.of(new SlotItem(Integer.parseInt(parts[0]), parts[1].strip()));
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
    }
}
