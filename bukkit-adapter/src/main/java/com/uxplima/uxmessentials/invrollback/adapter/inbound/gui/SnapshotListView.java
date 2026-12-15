package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec.Summary;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotListView {

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MessageSink messageSink;
    private final SnapshotRepository repository;
    private final SnapshotPreviewView preview;
    private final Clock clock;

    public SnapshotListView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            Messages messages,
            MessageSink messageSink,
            SnapshotRepository repository,
            SnapshotPreviewView preview,
            Clock clock) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void open(PlayerRef staff, PlayerRef target) {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        scheduler.async(() -> {
            List<Snapshot> snapshots = repository.list(target.uuid());
            if (snapshots.isEmpty()) {
                messageSink.deliver(
                        staff,
                        messages.resolve(
                                staff,
                                InvrollbackMessageKey.INVROLLBACK_NO_SNAPSHOTS,
                                Map.of("player", target.name())));
                return;
            }
            Instant now = clock.instant();
            List<SnapshotCard> cards = snapshots.stream()
                    .map(snapshot -> new SnapshotCard(snapshot, InventorySnapshotCodec.summarize(snapshot.contents())))
                    .toList();
            scheduler.onEntity(staff, () -> openResolved(staff, target, cards, now));
        });
    }

    private void openResolved(PlayerRef staff, PlayerRef target, List<SnapshotCard> cards, Instant now) {
        Player viewer = Bukkit.getPlayer(staff.uuid());
        if (viewer == null || !viewer.isOnline()) {
            return;
        }
        EntityListView.<SnapshotCard>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(EntityListLayout.paginatedDefault(Material.CHEST))
                .title(InvrollbackMessageKey.INVROLLBACK_GUI_TITLE)
                .navNames(InvrollbackMessageKey.INVROLLBACK_GUI_PREV, InvrollbackMessageKey.INVROLLBACK_GUI_NEXT)
                .entities(() -> cards)
                .iconRenderer((who, card, position) -> icon(who, target, card, now, position))
                .onSelect((clicker, card) -> preview.open(BukkitRefs.toRef(clicker), target, card.snapshot()))
                .build()
                .open(viewer, staff);
    }

    private ItemStack icon(PlayerRef viewer, PlayerRef target, SnapshotCard card, Instant now, int position) {
        Snapshot snapshot = card.snapshot();
        Summary summary = card.summary();
        Map<String, String> base = SnapshotDisplay.base(target, snapshot, summary, now);
        List<Component> lore = new ArrayList<>();
        lore.add(guiText.text(viewer, InvrollbackMessageKey.INVROLLBACK_GUI_INFO, base));
        summary.location()
                .ifPresent(where -> lore.add(guiText.text(
                        viewer, InvrollbackMessageKey.INVROLLBACK_GUI_LOCATION, SnapshotDisplay.location(where))));
        lore.add(guiText.text(viewer, InvrollbackMessageKey.INVROLLBACK_GUI_VIEW, base));
        return ItemBuilder.of(iconMaterial(snapshot.cause()))
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, InvrollbackMessageKey.INVROLLBACK_GUI_SNAPSHOT, base), lore, position))
                .build();
    }

    private static Material iconMaterial(SnapshotCause cause) {
        return switch (cause) {
            case DEATH -> Material.SKELETON_SKULL;
            case LOGOUT -> Material.ENDER_PEARL;
            case RESTORE -> Material.CLOCK;
        };
    }
}
