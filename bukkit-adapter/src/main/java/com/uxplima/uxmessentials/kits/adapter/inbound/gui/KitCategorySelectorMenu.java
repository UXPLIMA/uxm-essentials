package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.kits.application.KitEditor;
import com.uxplima.uxmessentials.kits.application.port.KitCategoryRepository;
import com.uxplima.uxmessentials.kits.domain.KitCategory;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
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
public final class KitCategorySelectorMenu {

    public static final String SPEC_ID = "kit-category-selector";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-category-selector.conf";

    private final Menus menus;
    private final Messages messages;
    private final Scheduler scheduler;
    private final KitCategoryRepository categoryRepository;
    private final KitEditor kitEditor;
    private final KitSettingsView settingsView;

    public KitCategorySelectorMenu(
            Menus menus,
            Messages messages,
            Scheduler scheduler,
            KitCategoryRepository categoryRepository,
            KitEditor kitEditor,
            KitSettingsView settingsView) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.kitEditor = Objects.requireNonNull(kitEditor, "kitEditor");
        this.settingsView = Objects.requireNonNull(settingsView, "settingsView");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(
                "kits:category-selector", ctx -> ctx.subject(Selection.class).categories());
        MenuText.text(
                bindings,
                "kit_category_icon",
                ctx -> KitCategoryIcons.material(categoryOf(ctx)).name());
        MenuText.markup(bindings, "kit_category_name", ctx -> categoryOf(ctx).displayName());
        MenuText.markup(bindings, "kit_category_lore", this::lore);
        bindings.action("kits:category-assign", this::assignClicked);
        bindings.action("kits:category-clear", this::clearClicked);
        bindings.action("kits:category-back", this::backClicked);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, KitDefinition kit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(kit, "kit");
        scheduler.onEntity(
                viewer, () -> menus.open(player, SPEC_ID, new Selection(kit, List.copyOf(categoryRepository.all()))));
    }

    private String lore(MenuContext ctx) {
        KitCategory category = categoryOf(ctx);
        List<String> lines = new ArrayList<>(category.displayLore());
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()),
                KitsMessageKey.KIT_EDITOR_CATEGORY_ICON_ID,
                Map.of("id", category.id())));
        lines.add("");
        lines.add(messages.resolve(
                BukkitRefs.toRef(ctx.viewer()), KitsMessageKey.KIT_EDITOR_CATEGORY_SELECTOR_SELECT_HINT, Map.of()));
        return String.join("\n", lines);
    }

    private void assignClicked(MenuActionContext ctx) {
        assign(ctx, Optional.of(ctx.entry(KitCategory.class).id()));
    }

    private void clearClicked(MenuActionContext ctx) {
        assign(ctx, Optional.empty());
    }

    private void backClicked(MenuActionContext ctx) {
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kitOf(ctx));
    }

    private void assign(MenuActionContext ctx, Optional<String> categoryId) {
        KitDefinition updated = kitOf(ctx).withCategoryId(categoryId);
        kitEditor.save(BukkitRefs.toRef(ctx.viewer()), updated);
        settingsView.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), updated);
    }

    private static KitCategory categoryOf(MenuContext ctx) {
        return ctx.entry(KitCategory.class);
    }

    private static KitDefinition kitOf(MenuActionContext ctx) {
        return ctx.subject(Selection.class).kit();
    }

    public record Selection(KitDefinition kit, List<KitCategory> categories) {

        public Selection {
            Objects.requireNonNull(kit, "kit");
            categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
        }
    }
}
