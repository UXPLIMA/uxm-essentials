package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.PdcFlag;

public final class OpenerItems {

    private static final String GIVEN_PREFIX = "opener-given-";

    private final Plugin plugin;
    private final NamespacedKey openerKey;
    private final ConcurrentHashMap<String, NamespacedKey> givenKeys = new ConcurrentHashMap<>();

    public OpenerItems(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.openerKey = new NamespacedKey(plugin, "menu-opener");
    }

    public ItemStack build(OpenerSpec opener) {
        Objects.requireNonNull(opener, "opener");
        OpenerSpec.Item icon = opener.item();
        ItemBuilder builder = ItemBuilder.of(icon.material());
        if (!icon.name().isBlank()) {
            builder.name(StyledText.render(icon.name()));
        }
        if (!icon.lore().isEmpty()) {
            builder.lore(renderLore(icon.lore()));
        }
        builder.editPersistentData(pdc -> pdc.set(openerKey, PersistentDataType.STRING, opener.menu()));
        return builder.build();
    }

    public Optional<String> menuOf(ItemStack item) {
        Objects.requireNonNull(item, "item");
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(meta.getPersistentDataContainer().get(openerKey, PersistentDataType.STRING));
    }

    public boolean hasGiven(Player player, String menuId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(menuId, "menuId");
        return PdcFlag.get(player.getPersistentDataContainer(), givenKey(menuId));
    }

    public void markGiven(Player player, String menuId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(menuId, "menuId");
        PdcFlag.set(player.getPersistentDataContainer(), givenKey(menuId), true);
    }

    private NamespacedKey givenKey(String menuId) {
        return givenKeys.computeIfAbsent(menuId, id -> new NamespacedKey(plugin, GIVEN_PREFIX + sanitize(id)));
    }

    private static List<Component> renderLore(List<String> lore) {
        return lore.stream().map(StyledText::render).toList();
    }

    private static String sanitize(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            boolean legal = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-';
            out.append(legal ? c : '_');
        }
        return out.toString();
    }
}
