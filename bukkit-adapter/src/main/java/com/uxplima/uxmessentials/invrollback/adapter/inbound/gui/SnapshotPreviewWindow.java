package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.ContentRegions;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotPreviewWindow {

    static final String SPEC_ID = "invrollback-snapshot-preview";
    static final String SPEC_RESOURCE = "modules/invrollback/gui/snapshot-preview.conf";
    static final String REGION = "invrollback:snapshot";

    static final int SNAPSHOT_SLOTS = 45;

    private static final int ROWS = 6;

    private final Menus menus;
    private final MenuSpec spec;

    public SnapshotPreviewWindow(Menus menus, Path dataFolder, Logger log) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.spec = MenuSpecs.loadOrBundled(
                SPEC_RESOURCE, Objects.requireNonNull(dataFolder, "dataFolder"), ROWS, EngineLog.of(log));
        List<Integer> slots = ContentRegions.slots(spec, REGION, SPEC_RESOURCE);
        if (slots.size() != SNAPSHOT_SLOTS) {
            throw new IllegalStateException(SPEC_RESOURCE + ": the '" + REGION + "' region must declare exactly "
                    + SNAPSHOT_SLOTS + " slots, one per slot the snapshot recorded, but declares " + slots.size()
                    + "; a shorter or longer region would show the snapshot's items in the wrong places");
        }
    }

    void register(MenuBindings bindings, SnapshotPreviewView view) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(view, "view");
        MenuText.markup(
                bindings,
                "invrollback_preview_title",
                ctx -> view.previewTitle(ctx.subject(SnapshotPreview.class), BukkitRefs.toRef(ctx.viewer())));
        MenuText.markup(
                bindings,
                "invrollback_info_lore",
                ctx -> view.infoLore(ctx.subject(SnapshotPreview.class), BukkitRefs.toRef(ctx.viewer())));
        bindings.action(
                "invrollback:restore",
                action -> view.onRestoreClick(action.subject(SnapshotPreview.class), action.player()));
        bindings.action(
                "invrollback:teleport",
                action -> view.onTeleportClick(action.subject(SnapshotPreview.class), action.player()));
        bindings.action(
                "invrollback:export",
                action -> view.onExportClick(action.subject(SnapshotPreview.class), action.player()));
        bindings.content(REGION, new SnapshotPreviewContent());
        menus.registerSpec(SPEC_ID, spec);
    }

    void open(SnapshotPreview preview) {
        LivePlayers.of(preview.staff()).ifPresent(staff -> menus.open(staff, SPEC_ID, preview));
    }
}
