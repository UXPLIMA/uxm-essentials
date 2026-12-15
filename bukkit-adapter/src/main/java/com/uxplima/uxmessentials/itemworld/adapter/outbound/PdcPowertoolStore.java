package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.itemworld.domain.PowertoolBinding;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PdcPowertoolStore {

    private static final String SEPARATOR = "\n";

    private final NamespacedKey key;

    public PdcPowertoolStore(Plugin plugin) {
        this.key = new NamespacedKey(Objects.requireNonNull(plugin, "plugin"), "powertool");
    }

    public void apply(ItemStack item, PowertoolBinding binding) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(binding, "binding");
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        if (binding.isClear()) {
            container.remove(key);
        } else {
            container.set(key, PersistentDataType.STRING, String.join(SEPARATOR, binding.commands()));
        }
        item.setItemMeta(meta);
    }

    public Optional<List<String>> commandsOf(ItemStack item) {
        Objects.requireNonNull(item, "item");
        if (!item.hasItemMeta()) {
            return Optional.empty();
        }
        String stored = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (stored == null || stored.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(List.of(stored.split(SEPARATOR)));
    }
}
