package com.uxplima.uxmessentials.shared.adapter.outbound.action;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.item.SerializedItems;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class ClickActionGifts {

    private final Function<String, Optional<ItemStack>> serializedResolver;
    private final Logger log;

    ClickActionGifts(Function<String, Optional<ItemStack>> serializedResolver, Logger log) {
        this.serializedResolver = Objects.requireNonNull(serializedResolver, "serializedResolver");
        this.log = Objects.requireNonNull(log, "log");
    }

    void give(Player viewer, String value) {
        ItemStack item = parse(value);
        if (item == null) {
            log.warn("event=click_action_unknown_give value={}", value);
            return;
        }
        var overflow = viewer.getInventory().addItem(item);
        if (overflow.isEmpty()) {
            return;
        }
        Location at = Objects.requireNonNull(viewer.getLocation(), "viewer location");
        for (ItemStack leftover : overflow.values()) {
            viewer.getWorld().dropItemNaturally(at, leftover);
        }
    }

    private @Nullable ItemStack parse(String value) {
        String spec = value.strip();
        if (SerializedItems.isSerialized(spec)) {
            return serializedResolver.apply(spec).orElse(null);
        }
        int colon = spec.indexOf(':');
        String materialName = colon < 0 ? spec : spec.substring(0, colon);
        Material material = Material.matchMaterial(materialName.strip());
        if (material == null || !material.isItem()) {
            return null;
        }
        int amount = colon < 0 ? 1 : parseAmount(spec.substring(colon + 1));
        return new ItemStack(material, amount);
    }

    private static int parseAmount(String raw) {
        try {
            int amount = Integer.parseInt(raw.strip().toLowerCase(Locale.ROOT));
            return amount > 0 ? amount : 1;
        } catch (NumberFormatException notANumber) {
            return 1;
        }
    }
}
