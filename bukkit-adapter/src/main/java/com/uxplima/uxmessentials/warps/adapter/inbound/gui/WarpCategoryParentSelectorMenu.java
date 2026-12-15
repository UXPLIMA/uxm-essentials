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
public final class WarpCategoryParentSelectorMenu {

    public static final String SPEC_ID = "warp-category-parent-selector";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-category-parent-selector.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final WarpCategoryRepository categoryRepository;
    private final WarpCategorySettingsView settingsView;

    public WarpCategoryParentSelectorMenu(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            WarpCategoryRepository categoryRepository,
            WarpCategorySettingsView settingsView) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.settingsView = Objects.requireNonNull(settingsView, "settingsView");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "warps:category-parent-selector",
                ctx -> ctx.subject(Selection.class).candidates());
        MenuText.text(
                bindings,
                "warp_parent_icon",
                ctx -> WarpCategoryIcons.material(candidateOf(ctx)).name());
        MenuText.markup(bindings, "warp_parent_name", ctx -> candidateOf(ctx).displayName());
        MenuText.markup(bindings, "warp_parent_lore", this::lore);
        bindings.action("warps:category-parent-assign", this::assignClicked);
        bindings.action("warps:category-parent-clear", this::clearClicked);
        bindings.action("warps:category-parent-back", this::backClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, WarpCategory category) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(category, "category");
        List<WarpCategory> candidates = categoryRepository.all().stream()
                .filter(candidate -> !candidate.id().equals(category.id()))
                .toList();
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, new Selection(category, candidates)));
    }

    private String lore(MenuContext ctx) {
        WarpCategory candidate = candidateOf(ctx);
        List<String> lines = new ArrayList<>(candidate.displayLore());
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                WarpsMessageKey.WARP_EDITOR_CATEGORY_ICON_ID,
                Map.of("id", candidate.id())));
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                WarpsMessageKey.WARP_EDITOR_CATEGORY_PARENT_SELECTOR_SELECT_HINT,
                Map.of()));
        return String.join("\n", lines);
    }

    private void assignClicked(MenuActionContext ctx) {
        assign(ctx, Optional.of(ctx.entry(WarpCategory.class).id()));
    }

    private void clearClicked(MenuActionContext ctx) {
        assign(ctx, Optional.empty());
    }

    private void backClicked(MenuActionContext ctx) {
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), editedOf(ctx));
    }

    private void assign(MenuActionContext ctx, Optional<String> parentId) {
        settingsView.edit(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                editedOf(ctx).id(),
                stored -> stored.withParentCategoryId(parentId));
    }

    private static WarpCategory candidateOf(MenuContext ctx) {
        return ctx.entry(WarpCategory.class);
    }

    private static WarpCategory editedOf(MenuActionContext ctx) {
        return ctx.subject(Selection.class).edited();
    }

    public record Selection(WarpCategory edited, List<WarpCategory> candidates) {

        public Selection {
            Objects.requireNonNull(edited, "edited");
            candidates = List.copyOf(Objects.requireNonNull(candidates, "candidates"));
        }
    }
}
