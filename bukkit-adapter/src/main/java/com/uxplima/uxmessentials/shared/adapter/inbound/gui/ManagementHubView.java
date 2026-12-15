package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ManagementHubView {

    private final Menus menus;
    private final GuiText guiText;
    private final Permissions permissions;
    private final ManagementGuiRegistry registry;
    private final EntityListLayout layout;

    public ManagementHubView(
            Menus menus,
            GuiText guiText,
            Permissions permissions,
            ManagementGuiRegistry registry,
            EntityListLayout layout) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.layout = Objects.requireNonNull(layout, "layout");
        registry.trail().attach(this::open);
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        view(viewer).open(player, viewer);
    }

    private EntityListView<ManagementGuiEntry> view(PlayerRef viewer) {
        return EntityListView.<ManagementGuiEntry>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(GuiMessageKey.HUB_TITLE)
                .navNames(GuiMessageKey.HUB_PREV, GuiMessageKey.HUB_NEXT)
                .entities(() -> registry.entriesFor(viewer, permissions))
                .iconRenderer(this::icon)
                .onSelect((player, entry) -> {
                    registry.trail().enter(player.getUniqueId(), entry.id());
                    entry.open(player, viewer);
                })
                .build();
    }

    private ItemStack icon(PlayerRef viewer, ManagementGuiEntry entry, int position) {
        Map<String, String> placeholders = Map.of("module", entry.id());
        return ItemBuilder.of(entry.icon())
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, entry.label()),
                        guiText.text(viewer, GuiMessageKey.hubEntryLore(entry.id()), placeholders),
                        position))
                .build();
    }
}
