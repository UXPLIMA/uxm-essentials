package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpManagerMenu {

    public static final String SPEC_ID = "warp-manager";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-manager.conf";

    private final Menus menus;
    private final Scheduler scheduler;
    private final WarpRepository repository;
    private final Messages messages;
    private final WarpEditorView editorView;
    private final WarpCategoryManagerMenu categoryManagerView;
    private final BiConsumer<Player, PlayerRef> createPrompt;

    public WarpManagerMenu(
            Menus menus,
            Scheduler scheduler,
            WarpRepository repository,
            Messages messages,
            WarpEditorView editorView,
            WarpCategoryManagerMenu categoryManagerView,
            BiConsumer<Player, PlayerRef> createPrompt) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
        this.categoryManagerView = Objects.requireNonNull(categoryManagerView, "categoryManagerView");
        this.createPrompt = Objects.requireNonNull(createPrompt, "createPrompt");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("warps:manager", ctx -> ctx.subject(WarpGrid.class).rows());
        MenuText.text(bindings, "warp_manager_icon", ctx -> material(rowOf(ctx)).name());
        MenuText.markup(bindings, "warp_manager_name", ctx -> name(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx)));
        MenuText.markup(bindings, "warp_manager_category", ctx -> category(BukkitRefs.toRef(ctx.viewer()), rowOf(ctx)));
        MenuText.text(
                bindings,
                "warp_manager_world",
                ctx -> rowOf(ctx).location().world().name());
        MenuText.text(
                bindings,
                "warp_manager_x",
                ctx -> Integer.toString(rowOf(ctx).location().blockX()));
        MenuText.text(
                bindings,
                "warp_manager_y",
                ctx -> Integer.toString(rowOf(ctx).location().blockY()));
        MenuText.text(
                bindings,
                "warp_manager_z",
                ctx -> Integer.toString(rowOf(ctx).location().blockZ()));
        bindings.action("warps:manager-edit", this::edit);
        bindings.action("warps:manager-create", this::create);
        bindings.action("warps:manager-categories", this::categories);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, snapshot()));
    }

    private WarpGrid snapshot() {
        return new WarpGrid(List.copyOf(repository.all()));
    }

    private Warp rowOf(MenuContext ctx) {
        return ctx.entry(Warp.class);
    }

    private void edit(MenuActionContext ctx) {
        editorView.open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                ctx.entry(Warp.class).name().value(),
                null);
    }

    private void create(MenuActionContext ctx) {
        createPrompt.accept(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private void categories(MenuActionContext ctx) {
        categoryManagerView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()));
    }

    private String name(PlayerRef viewer, Warp warp) {
        return messages.resolve(
                viewer,
                WarpsMessageKey.WARP_MENU_ENTRY_NAME,
                Map.of("warp", warp.name().value()));
    }

    private String category(PlayerRef viewer, Warp warp) {
        return warp.categoryId()
                .orElseGet(() -> messages.resolve(viewer, WarpsMessageKey.WARP_EDITOR_VALUE_NONE, Map.of()));
    }

    private Material material(Warp warp) {
        if (warp.iconMaterial().isPresent()) {
            Material parsed = Material.matchMaterial(warp.iconMaterial().get());
            if (parsed != null && parsed != Material.AIR) {
                return parsed;
            }
        }
        return Material.ENDER_PEARL;
    }

    public record WarpGrid(List<Warp> rows) {

        public WarpGrid {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }
}
