package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.TrustedMarkup;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.warps.application.UseWarp;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpBrowseMenu {

    public static final String SPEC_ID = "warp-browse";

    private static final String SPEC_RESOURCE = "modules/warps/gui/warp-browse.conf";

    private static final Material WARP_FALLBACK_ICON = Material.ENDER_PEARL;

    enum Kind {
        CATEGORY,
        WARP
    }

    private final Menus menus;
    private final Scheduler scheduler;
    private final UseWarp useWarp;
    private final Messages messages;
    private final WarpCategoryRepository categoryRepository;

    public WarpBrowseMenu(
            Menus menus,
            Scheduler scheduler,
            UseWarp useWarp,
            Messages messages,
            WarpCategoryRepository categoryRepository) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.useWarp = Objects.requireNonNull(useWarp, "useWarp");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("warps:browse", ctx -> ctx.subject(BrowseLevel.class).entries());
        bindings.condition(
                "warps:browse-empty",
                (ctx, args) -> ctx.subject(BrowseLevel.class).entries().isEmpty());
        MenuText.text(bindings, "warp_browse_icon", ctx -> rowOf(ctx).icon());
        MenuText.markup(bindings, "warp_browse_name", ctx -> rowOf(ctx).name());
        MenuText.markup(bindings, "warp_browse_lore", ctx -> rowOf(ctx).lore());
        bindings.action("warps:browse-click", this::click);
        bindings.action("warps:browse-back", this::back);
        bindings.condition(
                "warps:browse-has-parent",
                (ctx, args) -> ctx.subject(BrowseLevel.class).categoryId().isPresent());
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer, List<Warp> warps) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(warps, "warps");
        List<Warp> snapshot = List.copyOf(warps);
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, level(viewer, snapshot, Optional.empty())));
    }

    private BrowseRow rowOf(MenuContext ctx) {
        return ctx.entry(BrowseRow.class);
    }

    private BrowseLevel level(PlayerRef viewer, List<Warp> warps, Optional<String> categoryId) {
        List<BrowseRow> rows = new ArrayList<>();
        for (WarpCategory category : subCategories(categoryId)) {
            rows.add(categoryRow(viewer, category));
        }
        for (Warp warp : levelWarps(warps, categoryId)) {
            rows.add(warpRow(viewer, warp));
        }
        return new BrowseLevel(warps, categoryId, rows);
    }

    private List<WarpCategory> subCategories(Optional<String> categoryId) {
        return categoryRepository.all().stream()
                .filter(category -> category.parentCategoryId().equals(categoryId))
                .sorted(Comparator.comparingInt(WarpCategory::slot))
                .toList();
    }

    private static List<Warp> levelWarps(List<Warp> warps, Optional<String> categoryId) {
        return warps.stream()
                .filter(warp -> warp.categoryId().equals(categoryId))
                .toList();
    }

    private BrowseRow categoryRow(PlayerRef viewer, WarpCategory category) {
        return new BrowseRow(
                Kind.CATEGORY,
                category.id(),
                WarpCategoryIcons.material(category).name(),
                resolve(
                        viewer,
                        WarpsMessageKey.WARP_MENU_CATEGORY_NAME,
                        Map.of("category", TrustedMarkup.of(category.displayName()))),
                categoryLore(viewer, category));
    }

    private BrowseRow warpRow(PlayerRef viewer, Warp warp) {
        return new BrowseRow(
                Kind.WARP,
                warp.name().value(),
                warpMaterial(warp).name(),
                resolve(
                        viewer,
                        WarpsMessageKey.WARP_MENU_ENTRY_NAME,
                        Map.of("warp", warp.name().value())),
                warpLore(viewer, warp));
    }

    private String categoryLore(PlayerRef viewer, WarpCategory category) {
        if (!category.displayLore().isEmpty()) {
            return String.join("\n", category.displayLore());
        }
        return resolve(viewer, WarpsMessageKey.WARP_MENU_CATEGORY_LORE, Map.of());
    }

    private String warpLore(PlayerRef viewer, Warp warp) {
        List<String> lines = new ArrayList<>();
        lines.add(resolve(viewer, WarpsMessageKey.WARP_MENU_LORE_CRUMB, Map.of()));
        lines.add("");
        lines.add(resolve(viewer, WarpsMessageKey.WARP_MENU_LORE_INFORMATION_HEAD, Map.of()));
        if (warp.hasCost()) {
            lines.add(resolve(
                    viewer,
                    WarpsMessageKey.WARP_MENU_LORE_COST,
                    Map.of("amount", warp.cost().amount().toPlainString())));
        }
        warp.requiredPermission()
                .ifPresent(permission -> lines.add(
                        resolve(viewer, WarpsMessageKey.WARP_MENU_LORE_PERMISSION, Map.of("permission", permission))));
        var at = warp.location();
        lines.add(resolve(
                viewer,
                WarpsMessageKey.WARP_MENU_LORE_LOCATION,
                Map.of(
                        "world", at.world().name(),
                        "x", Integer.toString(at.blockX()),
                        "y", Integer.toString(at.blockY()),
                        "z", Integer.toString(at.blockZ()))));
        lines.add("");
        lines.add(resolve(
                viewer,
                WarpsMessageKey.WARP_MENU_LORE_USABLE,
                Map.of("warp", warp.name().value())));
        return String.join("\n", lines);
    }

    private void click(MenuActionContext ctx) {
        BrowseLevel level = ctx.subject(BrowseLevel.class);
        BrowseRow row = ctx.entry(BrowseRow.class);
        if (row.kind() == Kind.CATEGORY) {
            PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
            menus.open(ctx.viewer(), SPEC_ID, level(viewer, level.warps(), Optional.of(row.id())));
            return;
        }
        warp(ctx.player(), BukkitRefs.toRef(ctx.viewer()), row.id());
    }

    private void back(MenuActionContext ctx) {
        BrowseLevel level = ctx.subject(BrowseLevel.class);
        Optional<String> parentId =
                level.categoryId().flatMap(categoryRepository::find).flatMap(WarpCategory::parentCategoryId);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        menus.open(ctx.viewer(), SPEC_ID, level(viewer, level.warps(), parentId));
    }

    private void warp(Player player, PlayerRef viewer, String warpName) {
        scheduler.onEntity(viewer, () -> {
            useWarp.use(viewer, WarpName.of(warpName));
            player.closeInventory();
        });
    }

    private static Material warpMaterial(Warp warp) {
        if (warp.iconMaterial().isPresent()) {
            Material parsed = Material.matchMaterial(warp.iconMaterial().get());
            if (parsed != null && parsed != Material.AIR) {
                return parsed;
            }
        }
        return WARP_FALLBACK_ICON;
    }

    private String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    public record BrowseLevel(List<Warp> warps, Optional<String> categoryId, List<BrowseRow> entries) {

        public BrowseLevel {
            warps = List.copyOf(Objects.requireNonNull(warps, "warps"));
            Objects.requireNonNull(categoryId, "categoryId");
            entries = List.copyOf(Objects.requireNonNull(entries, "entries"));
        }
    }

    public record BrowseRow(Kind kind, String id, String icon, String name, String lore) {

        public BrowseRow {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(icon, "icon");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(lore, "lore");
        }
    }
}
