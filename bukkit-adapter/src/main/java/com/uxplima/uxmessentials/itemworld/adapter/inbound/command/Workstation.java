package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.List;

import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.MenuType;

import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowShown;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public enum Workstation {
    ANVIL(
            "anvil",
            null,
            ItemworldPermissions.WORKSTATION_ANVIL,
            "anvil",
            ItemworldMessageKey.STATION_ANVIL,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_ANVIL),
    WORKBENCH(
            "workbench",
            "craft",
            ItemworldPermissions.WORKSTATION_WORKBENCH,
            "crafting table",
            ItemworldMessageKey.STATION_WORKBENCH,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_WORKBENCH),
    ENDERCHEST(
            "enderchest",
            "echest",
            ItemworldPermissions.WORKSTATION_ENDERCHEST,
            "ender chest",
            ItemworldMessageKey.STATION_ENDERCHEST,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_ENDERCHEST),
    GRINDSTONE(
            "grindstone",
            null,
            ItemworldPermissions.WORKSTATION_GRINDSTONE,
            "grindstone",
            ItemworldMessageKey.STATION_GRINDSTONE,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_GRINDSTONE),
    CARTOGRAPHY(
            "cartography",
            null,
            ItemworldPermissions.WORKSTATION_CARTOGRAPHY,
            "cartography table",
            ItemworldMessageKey.STATION_CARTOGRAPHY,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_CARTOGRAPHY),
    LOOM(
            "loom",
            null,
            ItemworldPermissions.WORKSTATION_LOOM,
            "loom",
            ItemworldMessageKey.STATION_LOOM,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_LOOM),
    SMITHINGTABLE(
            "smithingtable",
            null,
            ItemworldPermissions.WORKSTATION_SMITHINGTABLE,
            "smithing table",
            ItemworldMessageKey.STATION_SMITHINGTABLE,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_SMITHINGTABLE),
    STONECUTTER(
            "stonecutter",
            null,
            ItemworldPermissions.WORKSTATION_STONECUTTER,
            "stonecutter",
            ItemworldMessageKey.STATION_STONECUTTER,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_STONECUTTER),
    FURNACE(
            "furnace",
            null,
            ItemworldPermissions.WORKSTATION_FURNACE,
            "furnace",
            ItemworldMessageKey.STATION_FURNACE,
            ItemworldMessageKey.GUI_HUB_WORKSTATION_FURNACE);

    private final String literal;
    private final @Nullable String alias;
    private final String permission;
    private final String displayName;
    private final ItemworldMessageKey nameKey;
    private final ItemworldMessageKey labelKey;

    Workstation(
            String literal,
            @Nullable String alias,
            String permission,
            String displayName,
            ItemworldMessageKey nameKey,
            ItemworldMessageKey labelKey) {
        this.literal = literal;
        this.alias = alias;
        this.permission = permission;
        this.displayName = displayName;
        this.nameKey = nameKey;
        this.labelKey = labelKey;
    }

    public String literal() {
        return literal;
    }

    public String permission() {
        return permission;
    }

    public String displayName() {
        return displayName;
    }

    public ItemworldMessageKey nameKey() {
        return nameKey;
    }

    public ItemworldMessageKey labelKey() {
        return labelKey;
    }

    List<String> aliases() {
        return alias == null ? List.of() : List.of(alias);
    }

    public boolean open(Player player) {
        if (this == ENDERCHEST) {
            player.openInventory(player.getEnderChest());
            return WindowShown.showing(player, player.getEnderChest());
        }
        InventoryView view =
                switch (this) {
                    case ANVIL -> MenuType.ANVIL.create(player);
                    case WORKBENCH -> MenuType.CRAFTING.create(player);
                    case GRINDSTONE -> MenuType.GRINDSTONE.create(player);
                    case CARTOGRAPHY -> MenuType.CARTOGRAPHY_TABLE.create(player);
                    case LOOM -> MenuType.LOOM.create(player);
                    case SMITHINGTABLE -> MenuType.SMITHING.create(player);
                    case STONECUTTER -> MenuType.STONECUTTER.create(player);
                    case FURNACE -> MenuType.FURNACE.create(player);
                    case ENDERCHEST -> throw new IllegalStateException("the ender chest opens its own inventory");
                };
        player.openInventory(view);
        return WindowShown.showing(player, view.getTopInventory());
    }
}
