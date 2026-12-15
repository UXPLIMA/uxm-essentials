package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.kits.application.ClaimKit;
import com.uxplima.uxmessentials.kits.application.KitAccess;
import com.uxplima.uxmessentials.kits.application.port.KitCategoryRepository;
import com.uxplima.uxmessentials.kits.domain.KitCategory;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.PinnedEntry;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitBrowseMenu {

    public static final String SPEC_ID = "kit-browse";

    private static final String SPEC_RESOURCE = "modules/kits/gui/kit-browse.conf";

    private static final int FLOWS = -1;

    enum Kind {
        CATEGORY,
        KIT
    }

    private final Menus menus;
    private final Scheduler scheduler;
    private final ClaimKit claimKit;
    private final Notifier notifier;
    private final KitCategoryRepository categoryRepository;
    private final KitAccess access;
    private final KitPreviewView preview;
    private final KitIconRenderer iconRenderer;

    public KitBrowseMenu(
            Menus menus,
            Scheduler scheduler,
            ClaimKit claimKit,
            Notifier notifier,
            KitCategoryRepository categoryRepository,
            KitAccess access,
            KitPreviewView preview,
            Messages messages,
            GuiLayout layout,
            Clock clock) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.claimKit = Objects.requireNonNull(claimKit, "claimKit");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.access = Objects.requireNonNull(access, "access");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.iconRenderer = new KitIconRenderer(
                Objects.requireNonNull(messages, "messages"),
                access,
                Objects.requireNonNull(layout, "layout"),
                MiniMessage.miniMessage(),
                Objects.requireNonNull(clock, "clock"));
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("kits:browse", ctx -> ctx.subject(BrowseLevel.class).entries());
        bindings.condition(
                "kits:browse-empty",
                (ctx, args) -> ctx.subject(BrowseLevel.class).entries().isEmpty());
        MenuText.text(bindings, "kit_browse_icon", ctx -> rowOf(ctx).icon());
        MenuText.markup(bindings, "kit_browse_name", ctx -> rowOf(ctx).name());
        MenuText.markup(bindings, "kit_browse_lore", ctx -> rowOf(ctx).lore());
        bindings.action("kits:browse-click", this::click);
        bindings.action("kits:browse-back", this::back);
        bindings.condition(
                "kits:browse-has-parent",
                (ctx, args) -> ctx.subject(BrowseLevel.class).categoryId().isPresent());
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, List<KitDefinition> kits) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(kits, "kits");
        List<KitDefinition> snapshot = List.copyOf(kits);
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, level(viewer, snapshot, Optional.empty())));
    }

    private BrowseRow rowOf(MenuContext ctx) {
        return ctx.entry(BrowseRow.class);
    }

    private BrowseLevel level(PlayerRef viewer, List<KitDefinition> kits, Optional<String> categoryId) {
        List<BrowseRow> rows = new ArrayList<>();
        for (KitCategory category : subCategories(categoryId)) {
            rows.add(categoryRow(viewer, category));
        }
        for (KitDefinition kit : levelKits(kits, categoryId)) {
            rows.add(kitRow(viewer, kit));
        }
        return new BrowseLevel(kits, categoryId, rows);
    }

    private List<KitCategory> subCategories(Optional<String> categoryId) {
        return categoryRepository.all().stream()
                .filter(category -> category.parentCategoryId().equals(categoryId))
                .sorted(Comparator.comparingInt(KitCategory::slot))
                .toList();
    }

    private static List<KitDefinition> levelKits(List<KitDefinition> kits, Optional<String> categoryId) {
        return kits.stream()
                .filter(kit -> kit.categoryId().equals(categoryId))
                .sorted(Comparator.comparingInt(KitDefinition::priority)
                        .reversed()
                        .thenComparing(kit -> kit.id().value()))
                .toList();
    }

    private BrowseRow categoryRow(PlayerRef viewer, KitCategory category) {
        return new BrowseRow(
                Kind.CATEGORY,
                category.id(),
                iconRenderer.categoryMaterialName(category),
                iconRenderer.categoryNameSource(viewer, category),
                iconRenderer.categoryLoreSource(viewer, category),
                category.slot());
    }

    private BrowseRow kitRow(PlayerRef viewer, KitDefinition base) {
        KitDefinition variant = iconRenderer.variantOf(viewer, base);
        return new BrowseRow(
                Kind.KIT,
                base.id().value(),
                iconRenderer.kitMaterialName(viewer, variant),
                iconRenderer.kitNameSource(viewer, variant),
                iconRenderer.kitLoreSource(viewer, variant),
                FLOWS);
    }

    private void click(MenuActionContext ctx) {
        BrowseLevel level = ctx.subject(BrowseLevel.class);
        BrowseRow row = ctx.entry(BrowseRow.class);
        if (row.kind() == Kind.CATEGORY) {
            PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
            menus.open(ctx.viewer(), SPEC_ID, level(viewer, level.kits(), Optional.of(row.id())));
            return;
        }
        kitClick(ctx, level, row);
    }

    private void kitClick(MenuActionContext ctx, BrowseLevel level, BrowseRow row) {
        Optional<KitDefinition> kit = findKit(level, row.id());
        if (kit.isEmpty()) {
            return;
        }
        switch (ctx.clickKind()) {
            case RIGHT, SHIFT_RIGHT -> previewKit(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit.get());
            default -> claim(ctx.player(), BukkitRefs.toRef(ctx.viewer()), kit.get());
        }
    }

    private static Optional<KitDefinition> findKit(BrowseLevel level, String kitId) {
        return level.kits().stream()
                .filter(kit -> kit.id().value().equals(kitId))
                .findFirst();
    }

    private void back(MenuActionContext ctx) {
        BrowseLevel level = ctx.subject(BrowseLevel.class);
        Optional<String> parentId =
                level.categoryId().flatMap(categoryRepository::find).flatMap(KitCategory::parentCategoryId);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        menus.open(ctx.viewer(), SPEC_ID, level(viewer, level.kits(), parentId));
    }

    private void claim(Player player, PlayerRef viewer, KitDefinition kit) {
        scheduler.onEntity(viewer, () -> {
            var unused = claimKit.claim(viewer, kit.id());
            if (kit.closeOnClaim()) {
                player.closeInventory();
            }
        });
    }

    private void previewKit(Player player, PlayerRef viewer, KitDefinition kit) {
        if (!kit.preview()) {
            notifier.send(
                    viewer,
                    KitsMessageKey.KIT_MENU_PREVIEW_DENIED,
                    Map.of("kit", kit.id().value()));
            return;
        }
        preview.open(player, viewer, access.resolveVariant(viewer, kit));
    }

    public record BrowseLevel(List<KitDefinition> kits, Optional<String> categoryId, List<BrowseRow> entries) {

        public BrowseLevel {
            kits = List.copyOf(Objects.requireNonNull(kits, "kits"));
            Objects.requireNonNull(categoryId, "categoryId");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }

    public record BrowseRow(Kind kind, String id, String icon, String name, String lore, int pinnedSlot)
            implements PinnedEntry {

        public BrowseRow {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(lore, "lore");
        }
    }
}
