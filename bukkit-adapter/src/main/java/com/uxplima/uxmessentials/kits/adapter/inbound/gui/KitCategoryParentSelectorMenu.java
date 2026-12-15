package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.application.port.KitCategoryRepository;
import com.uxplima.uxmessentials.kits.domain.KitCategory;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitCategoryParentSelectorMenu {

    public static final String SPEC_ID = "kit-category-parent-selector";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-category-parent-selector.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final KitCategoryRepository categoryRepository;
    private final KitCategorySettingsView settingsView;

    public KitCategoryParentSelectorMenu(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            KitCategoryRepository categoryRepository,
            KitCategorySettingsView settingsView) {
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
                "kits:category-parent-selector",
                ctx -> ctx.subject(Selection.class).candidates());
        MenuText.text(
                bindings,
                "kit_parent_icon",
                ctx -> KitCategoryIcons.material(candidateOf(ctx)).name());
        MenuText.markup(bindings, "kit_parent_name", ctx -> candidateOf(ctx).displayName());
        MenuText.markup(bindings, "kit_parent_lore", this::lore);
        bindings.action("kits:category-parent-assign", this::assignClicked);
        bindings.action("kits:category-parent-clear", this::clearClicked);
        bindings.action("kits:category-parent-back", this::backClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, KitCategory category) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(category, "category");
        List<KitCategory> candidates = categoryRepository.all().stream()
                .filter(candidate -> !candidate.id().equals(category.id()))
                .toList();
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, new Selection(category, candidates)));
    }

    private String lore(MenuContext ctx) {
        KitCategory candidate = candidateOf(ctx);
        List<String> lines = new ArrayList<>(candidate.displayLore());
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                KitsMessageKey.KIT_EDITOR_CATEGORY_ICON_ID,
                Map.of("id", candidate.id())));
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                KitsMessageKey.KIT_EDITOR_CATEGORY_PARENT_SELECTOR_SELECT_HINT,
                Map.of()));
        return String.join("\n", lines);
    }

    private void assignClicked(MenuActionContext ctx) {
        assign(ctx, Optional.of(ctx.entry(KitCategory.class).id()));
    }

    private void clearClicked(MenuActionContext ctx) {
        assign(ctx, Optional.empty());
    }

    private void backClicked(MenuActionContext ctx) {
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), editedOf(ctx));
    }

    private void assign(MenuActionContext ctx, Optional<String> parentId) {
        KitCategory updated = editedOf(ctx).withParentCategoryId(parentId);
        categoryRepository.save(updated);
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), updated);
    }

    private static KitCategory candidateOf(MenuContext ctx) {
        return ctx.entry(KitCategory.class);
    }

    private static KitCategory editedOf(MenuActionContext ctx) {
        return ctx.subject(Selection.class).edited();
    }

    public record Selection(KitCategory edited, List<KitCategory> candidates) {

        public Selection {
            Objects.requireNonNull(edited, "edited");
            candidates = List.copyOf(Objects.requireNonNull(candidates, "candidates"));
        }
    }
}
