package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpCategorySelectorMenu {

    public static final String SPEC_ID = "warp-category-selector";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-category-selector.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final WarpCategoryRepository categoryRepository;
    private final WarpEditorView editorView;

    public WarpCategorySelectorMenu(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            WarpCategoryRepository categoryRepository,
            WarpEditorView editorView) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.editorView = Objects.requireNonNull(editorView, "editorView");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "warps:category-selector", ctx -> ctx.subject(Selection.class).categories());
        MenuText.text(
                bindings,
                "warp_category_icon",
                ctx -> WarpCategoryIcons.material(categoryOf(ctx)).name());
        MenuText.markup(bindings, "warp_category_name", ctx -> categoryOf(ctx).displayName());
        MenuText.markup(bindings, "warp_category_lore", this::lore);
        bindings.action("warps:category-assign", this::assignClicked);
        bindings.action("warps:category-clear", this::clearClicked);
        bindings.action("warps:category-back", this::backClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, String warpName) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(warpName, "warpName");
        scheduler.onEntity(
                viewer,
                () -> menus.open(player, SPEC_ID, new Selection(warpName, List.copyOf(categoryRepository.all()))));
    }

    private String lore(MenuContext ctx) {
        WarpCategory category = categoryOf(ctx);
        List<String> lines = new ArrayList<>(category.displayLore());
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                WarpsMessageKey.WARP_EDITOR_CATEGORY_ICON_ID,
                Map.of("id", category.id())));
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()), WarpsMessageKey.WARP_EDITOR_CATEGORY_SELECTOR_SELECT_HINT, Map.of()));
        return String.join("\n", lines);
    }

    private void assignClicked(MenuActionContext ctx) {
        assign(ctx, Optional.of(ctx.entry(WarpCategory.class).id()));
    }

    private void clearClicked(MenuActionContext ctx) {
        assign(ctx, Optional.empty());
    }

    private void backClicked(MenuActionContext ctx) {
        editorView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), warpNameOf(ctx), null);
    }

    private void assign(MenuActionContext ctx, Optional<String> categoryId) {
        String warpName = warpNameOf(ctx);
        Player player = ctx.player();
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        editorView.editServerWarp(
                warpName,
                player,
                viewer,
                warp -> warp.withCategoryId(categoryId),
                () -> editorView.open(player, viewer, warpName, null));
    }

    private static WarpCategory categoryOf(MenuContext ctx) {
        return ctx.entry(WarpCategory.class);
    }

    private static String warpNameOf(MenuActionContext ctx) {
        return ctx.subject(Selection.class).warpName();
    }

    public record Selection(String warpName, List<WarpCategory> categories) {

        public Selection {
            Objects.requireNonNull(warpName, "warpName");
            categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
        }
    }
}
