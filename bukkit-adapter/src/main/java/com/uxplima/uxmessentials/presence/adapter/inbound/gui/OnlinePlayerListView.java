package com.uxplima.uxmessentials.presence.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.SkullData;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OnlinePlayerListView {

    private final GuiText guiText;
    private final AtomicReference<List<Entry>> snapshot = new AtomicReference<>(List.of());
    private final EntityListView<Entry> view;

    public OnlinePlayerListView(Menus menus, GuiText guiText, Scheduler scheduler, EntityListLayout layout) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(layout, "layout");
        this.view = EntityListView.<Entry>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(PresenceMessageKey.LIST_GUI_TITLE)
                .emptyTitle(PresenceMessageKey.LIST_GUI_EMPTY_TITLE)
                .navNames(PresenceMessageKey.LIST_GUI_PREV, PresenceMessageKey.LIST_GUI_NEXT)
                .entities(snapshot::get)
                .onSelect((player, entry) -> {})
                .iconRenderer(this::head)
                .build();
    }

    public void open(Player player, PlayerRef viewer, List<Entry> roster) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(roster, "roster");
        snapshot.set(List.copyOf(roster));
        view.open(player, viewer);
    }

    private ItemStack head(PlayerRef viewer, Entry entry, int position) {
        Map<String, String> placeholders =
                Map.of("player", entry.name(), "world", entry.world(), "status", entry.status());
        return ItemBuilder.of(Material.PLAYER_HEAD)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, PresenceMessageKey.LIST_GUI_ENTRY_NAME, placeholders),
                        guiText.text(viewer, PresenceMessageKey.LIST_GUI_ENTRY_LORE, placeholders),
                        position))
                .skull(SkullData.ofUuid(entry.uuid()))
                .build();
    }

    public record Entry(UUID uuid, String name, String world, String status) {

        public Entry {
            Objects.requireNonNull(uuid, "uuid");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(status, "status");
        }
    }
}
