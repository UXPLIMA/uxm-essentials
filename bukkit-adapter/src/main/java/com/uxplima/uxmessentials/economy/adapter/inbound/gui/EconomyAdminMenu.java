package com.uxplima.uxmessentials.economy.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.PlayerPickerView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyAdminMenu {

    public static final String SPEC_ID = "economy-admin";

    private static final String SPEC_RESOURCE = "modules/economy/gui/economy-admin.conf";
    private static final int ROWS = 3;

    private final Menus menus;
    private final Scheduler scheduler;
    private final PlayerPickerView picker;
    private final PlayerLookup players;
    private final EconomyTargetMenu targetMenu;
    private final EconomyBulkMenu bulkMenu;
    private final TransactionsHistoryMenu historyView;

    public EconomyAdminMenu(
            Menus menus,
            Scheduler scheduler,
            PlayerPickerView picker,
            PlayerLookup players,
            EconomyTargetMenu targetMenu,
            EconomyBulkMenu bulkMenu,
            TransactionsHistoryMenu historyView) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.picker = Objects.requireNonNull(picker, "picker");
        this.players = Objects.requireNonNull(players, "players");
        this.targetMenu = Objects.requireNonNull(targetMenu, "targetMenu");
        this.bulkMenu = Objects.requireNonNull(bulkMenu, "bulkMenu");
        this.historyView = Objects.requireNonNull(historyView, "historyView");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.action("economy:admin-manage", this::openPicker);
        bindings.action("economy:admin-bulk", this::openBulk);
        bindings.action("economy:admin-history", this::openGlobalHistory);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, ROWS, EngineLog.of(log)));
    }

    public void open(Player viewer, PlayerRef viewerRef) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(viewerRef, "viewerRef");
        menus.open(viewer, SPEC_ID, viewerRef);
    }

    private void openPicker(MenuActionContext ctx) {
        Player viewer = ctx.player();
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        PlayerPickerView.Request request = new PlayerPickerView.Request(
                EconomyMessageKey.ECO_ADMIN_GUI_PICK_TITLE,
                target -> targetMenu.open(viewer, viewerRef, target),
                this::resolveOffline,
                EconomyMessageKey.ECO_ADMIN_TARGET_UNKNOWN);
        picker.open(viewer, viewerRef, request);
    }

    private NameMatch resolveOffline(String name) {
        return players.matchByName(name);
    }

    private void openBulk(MenuActionContext ctx) {
        bulkMenu.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private void openGlobalHistory(MenuActionContext ctx) {
        PlayerRef viewerRef = BukkitRefs.toRef(ctx.viewer());
        scheduler.onEntity(viewerRef, () -> historyView.open(ctx.viewer(), null, "Global"));
    }
}
