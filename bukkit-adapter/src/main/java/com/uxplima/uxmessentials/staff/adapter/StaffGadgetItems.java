package com.uxplima.uxmessentials.staff.adapter;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class StaffGadgetItems {

    private final NamespacedKey key;

    public StaffGadgetItems(Plugin plugin) {
        this.key = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "staff-gadget");
    }

    public ItemStack build(StaffSettings.GadgetSpec spec, UUID holder) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(holder, "holder");
        Component name = StyledText.render(HudText.lineFor(holder, spec.name()));
        return ItemBuilder.of(spec.material())
                .name(name)
                .editPersistentData(container -> container.set(
                        key, PersistentDataType.STRING, spec.gadget().tag()))
                .build();
    }

    public Optional<StaffGadget> gadgetOf(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        String tag = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (tag == null || tag.isBlank()) {
            return Optional.empty();
        }
        return StaffGadget.fromTag(tag);
    }

    public boolean isGadget(@Nullable ItemStack item) {
        return gadgetOf(item).isPresent();
    }
}
