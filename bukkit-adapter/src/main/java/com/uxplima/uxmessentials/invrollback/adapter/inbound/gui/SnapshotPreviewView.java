package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec;
import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec.Summary;
import com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotPreviewView {

    private final Messages messages;
    private final Scheduler scheduler;
    private final Clock clock;
    private final SnapshotPreviewWindow window;
    private final SnapshotRestorer restorer;
    private final SnapshotTeleporter teleporter;
    private final SnapshotExporter exporter;

    public SnapshotPreviewView(
            Messages messages,
            Scheduler scheduler,
            Clock clock,
            SnapshotPreviewWindow window,
            SnapshotRestorer restorer,
            SnapshotTeleporter teleporter,
            SnapshotExporter exporter) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.window = Objects.requireNonNull(window, "window");
        this.restorer = Objects.requireNonNull(restorer, "restorer");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.exporter = Objects.requireNonNull(exporter, "exporter");
    }

    public void register(MenuBindings bindings) {
        window.register(bindings, this);
    }

    public void open(PlayerRef staff, PlayerRef target, Snapshot snapshot) {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(snapshot, "snapshot");
        scheduler.onEntity(staff, () -> window.open(new SnapshotPreview(staff, target, snapshot)));
    }

    String previewTitle(SnapshotPreview preview, PlayerRef viewer) {
        return messages.resolve(viewer, InvrollbackMessageKey.INVROLLBACK_GUI_PREVIEW_TITLE, base(preview));
    }

    String infoLore(SnapshotPreview preview, PlayerRef viewer) {
        Summary summary = summarize(preview);
        List<String> lines = new ArrayList<>();
        lines.add(messages.resolve(viewer, InvrollbackMessageKey.INVROLLBACK_GUI_INFO, base(preview)));
        summary.location()
                .ifPresent(position -> lines.add(messages.resolve(
                        viewer, InvrollbackMessageKey.INVROLLBACK_GUI_LOCATION, SnapshotDisplay.location(position))));
        return String.join("\n", lines);
    }

    void onRestoreClick(SnapshotPreview preview, Player viewer) {
        viewer.closeInventory();
        restorer.restore(BukkitRefs.toRef(viewer), preview.target(), preview.snapshotId());
    }

    void onTeleportClick(SnapshotPreview preview, Player viewer) {
        viewer.closeInventory();
        teleporter.teleport(BukkitRefs.toRef(viewer), preview.target(), preview.snapshot());
    }

    void onExportClick(SnapshotPreview preview, Player viewer) {
        viewer.closeInventory();
        exporter.export(BukkitRefs.toRef(viewer), preview.target(), preview.snapshot());
    }

    private Map<String, String> base(SnapshotPreview preview) {
        return SnapshotDisplay.base(preview.target(), preview.snapshot(), summarize(preview), clock.instant());
    }

    private static Summary summarize(SnapshotPreview preview) {
        return InventorySnapshotCodec.summarize(preview.snapshot().contents());
    }
}
