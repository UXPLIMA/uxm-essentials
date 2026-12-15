package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpBrowse;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCard;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpCategoriesMenu {

    public static final String SPEC_ID = "pwarp-categories";

    public static final String CATEGORY_SOURCE = "playerwarps:categories";

    public static final String SPONSOR_SOURCE = "playerwarps:sponsors";

    private static final String SPEC_RESOURCE = "modules/playerwarps/gui/pwarp-categories.conf";

    private static final Material FALLBACK_ICON = Material.CHEST;

    private static final Material SPONSOR_FALLBACK_ICON = Material.DIAMOND;

    private static final int SPONSOR_SLOTS = 3;

    private static final List<DefaultCategory> DEFAULT_CATEGORIES = List.of(
            new DefaultCategory("building", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_BUILDING, "OAK_PLANKS", 0),
            new DefaultCategory("shop", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_SHOP, "EMERALD", 1),
            new DefaultCategory("pvp", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_PVP, "IRON_SWORD", 2),
            new DefaultCategory("farm", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_FARM, "WHEAT", 3),
            new DefaultCategory("redstone", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_REDSTONE, "REDSTONE", 4),
            new DefaultCategory("misc", PlayerwarpsMessageKey.PWARP_GUI_CATEGORIES_CAT_MISC, "CHEST", 5));

    private final Menus menus;
    private final Scheduler scheduler;
    private final WarpCategoryRepository categories;
    private final Messages messages;
    private final PlayerWarpBrowse browse;
    private final BrowseOpener browseOpener;
    private final BiConsumer<Player, PlayerWarpName> openView;
    private final boolean sponsorEnabled;

    public PlayerWarpCategoriesMenu(
            Menus menus,
            Scheduler scheduler,
            WarpCategoryRepository categories,
            Messages messages,
            PlayerWarpBrowse browse,
            BrowseOpener browseOpener,
            BiConsumer<Player, PlayerWarpName> openView,
            SponsorConfig sponsorConfig) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.categories = Objects.requireNonNull(categories, "categories");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.browse = Objects.requireNonNull(browse, "browse");
        this.browseOpener = Objects.requireNonNull(browseOpener, "browseOpener");
        this.openView = Objects.requireNonNull(openView, "openView");
        this.sponsorEnabled =
                Objects.requireNonNull(sponsorConfig, "sponsorConfig").enabled();
    }

    private record DefaultCategory(String id, PlayerwarpsMessageKey nameKey, String material, int slot) {}

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list(CATEGORY_SOURCE, ctx -> ctx.subject(Subject.class).categories());
        bindings.list(SPONSOR_SOURCE, ctx -> ctx.subject(Subject.class).sponsors());
        MenuText.text(bindings, "pwarp_category_icon", this::icon);
        MenuText.markup(
                bindings,
                "pwarp_category_name",
                ctx -> ctx.entry(WarpCategory.class).displayName());
        MenuText.text(bindings, "pwarp_sponsor_icon", this::sponsorIcon);
        MenuText.text(bindings, "pwarp_sponsor_name", ctx -> sponsorName(ctx.entry(WarpCard.class)));
        MenuText.text(
                bindings,
                "pwarp_sponsor_owner",
                ctx -> ctx.entry(WarpCard.class).ownerName());
        bindings.action(
                "playerwarps:browse-all",
                ctx -> browseOpener.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), Map.of()));
        bindings.action("playerwarps:browse-mine", ctx -> openBrowse(ctx, "owner"));
        bindings.action("playerwarps:browse-favourites", ctx -> openBrowse(ctx, "favouritesOf"));
        bindings.action(
                "playerwarps:browse-top",
                ctx -> browseOpener.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), Map.of("sort", "rating")));
        bindings.action("playerwarps:category-open", this::openCategory);
        bindings.action("playerwarps:sponsor-open", this::openSponsor);
        bindings.action("playerwarps:open-categories", ctx -> open(ctx.player(), BukkitRefs.toRef(ctx.viewer())));
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            Subject subject = new Subject(snapshotCategories(viewer), snapshotSponsors());
            scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, subject));
        });
    }

    private void openBrowse(MenuActionContext ctx, String key) {
        browseOpener.open(
                ctx.player(),
                BukkitRefs.toRef(ctx.viewer()),
                Map.of(key, ctx.viewer().getUniqueId().toString()));
    }

    private void openCategory(MenuActionContext ctx) {
        WarpCategory category = ctx.entry(WarpCategory.class);
        browseOpener.open(ctx.player(), BukkitRefs.toRef(ctx.viewer()), Map.of("category", category.id()));
    }

    private void openSponsor(MenuActionContext ctx) {
        WarpCard sponsor = ctx.entry(WarpCard.class);
        openView.accept(ctx.viewer(), PlayerWarpName.of(sponsor.name()));
    }

    private String icon(MenuContext ctx) {
        return ctx.entry(WarpCategory.class).displayMaterial().orElse(FALLBACK_ICON.name());
    }

    private String sponsorIcon(MenuContext ctx) {
        String token = ctx.entry(WarpCard.class).icon();
        return token != null && !token.isBlank() ? token : SPONSOR_FALLBACK_ICON.name();
    }

    private static String sponsorName(WarpCard card) {
        String display = card.displayName();
        return display != null && !display.isBlank() ? display : card.name();
    }

    private List<WarpCard> snapshotSponsors() {
        if (!sponsorEnabled) {
            return List.of();
        }
        try {
            return browse.activeSponsors(SPONSOR_SLOTS);
        } catch (RuntimeException failure) {
            return List.of();
        }
    }

    private List<WarpCategory> snapshotCategories(PlayerRef viewer) {
        try {
            List<WarpCategory> defined = categories.all().stream()
                    .sorted(Comparator.comparingInt(WarpCategory::slot).thenComparing(WarpCategory::id))
                    .toList();
            return defined.isEmpty() ? defaultCategories(viewer) : defined;
        } catch (RuntimeException failure) {
            return defaultCategories(viewer);
        }
    }

    private List<WarpCategory> defaultCategories(PlayerRef viewer) {
        return DEFAULT_CATEGORIES.stream()
                .map(def -> new WarpCategory(
                        def.id(),
                        messages.resolve(viewer, def.nameKey(), Map.of()),
                        Optional.of(def.material()),
                        List.of(),
                        def.slot(),
                        Optional.empty()))
                .toList();
    }

    @FunctionalInterface
    public interface BrowseOpener {
        void open(Player player, PlayerRef viewer, Map<String, String> filters);
    }

    public record Subject(List<WarpCategory> categories, List<WarpCard> sponsors) {

        public Subject {
            categories = List.copyOf(Objects.requireNonNull(categories, "categories"));
            sponsors = List.copyOf(Objects.requireNonNull(sponsors, "sponsors"));
        }
    }
}
