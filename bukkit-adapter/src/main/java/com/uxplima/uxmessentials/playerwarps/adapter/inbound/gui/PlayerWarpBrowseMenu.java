package com.uxplima.uxmessentials.playerwarps.adapter.inbound.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerwarps.application.SponsorConfig;
import com.uxplima.uxmessentials.playerwarps.application.UsePlayerWarp;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpBrowse;
import com.uxplima.uxmessentials.playerwarps.domain.Page;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCard;
import com.uxplima.uxmessentials.playerwarps.domain.WarpQuery;
import com.uxplima.uxmessentials.playerwarps.domain.WarpSort;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.PageRequest;
import com.uxplima.uxmlib.menu.eval.PagedResult;
import com.uxplima.uxmlib.menu.eval.PinnedEntry;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerWarpBrowseMenu {

    public static final String SPEC_ID = "pwarp-browse";

    public static final String LIST_SOURCE = "playerwarps:browse";

    private static final String SPEC_RESOURCE = "modules/playerwarps/gui/pwarp-browse.conf";

    private static final Material FALLBACK_ICON = Material.ENDER_PEARL;

    private static final WarpSort DEFAULT_SORT = WarpSort.RATING;

    private static final int EMPTY_SLOT = 22;

    private static final Tile EMPTY = new Tile(
            "",
            null,
            "",
            "",
            null,
            Material.BARRIER.name(),
            0L,
            0.0,
            0,
            0,
            BigDecimal.ZERO,
            "",
            WarpAccess.PUBLIC,
            false,
            EMPTY_SLOT);

    private final Menus menus;
    private final Scheduler scheduler;
    private final PlayerWarpBrowse browse;
    private final UsePlayerWarp usePlayerWarp;
    private final Messages messages;
    private final BiConsumer<Player, PlayerWarpName> openView;
    private final boolean sponsorEnabled;
    private final int sponsorSlots;

    public PlayerWarpBrowseMenu(
            Menus menus,
            Scheduler scheduler,
            PlayerWarpBrowse browse,
            UsePlayerWarp usePlayerWarp,
            Messages messages,
            BiConsumer<Player, PlayerWarpName> openView,
            SponsorConfig sponsorConfig) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.browse = Objects.requireNonNull(browse, "browse");
        this.usePlayerWarp = Objects.requireNonNull(usePlayerWarp, "usePlayerWarp");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.openView = Objects.requireNonNull(openView, "openView");
        Objects.requireNonNull(sponsorConfig, "sponsorConfig");
        this.sponsorEnabled = sponsorConfig.enabled();
        this.sponsorSlots = sponsorConfig.slots();
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.pagedList(LIST_SOURCE, this::page);
        MenuText.text(bindings, "pwarp_browse_icon", ctx -> icon(tileOf(ctx)));
        MenuText.markup(bindings, "pwarp_browse_name", this::name);
        MenuText.markup(bindings, "pwarp_browse_lore", this::lore);
        bindings.action("playerwarps:browse-click", this::click);
        bindings.action("playerwarps:browse-teleport", this::teleport);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 6, EngineLog.of(log)));
    }

    public void open(Player player, PlayerRef viewer) {
        open(player, viewer, Map.of());
    }

    public void open(Player player, PlayerRef viewer, Map<String, String> presetFilters) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(presetFilters, "presetFilters");
        Position position = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "location"));
        Subject subject = new Subject(Optional.of(position), Map.copyOf(presetFilters));
        scheduler.onEntity(viewer, () -> menus.open(player, SPEC_ID, subject));
    }

    private PagedResult<Tile> page(MenuContext ctx, PageRequest request) {
        Subject subject = ctx.subject(Subject.class);
        Map<String, String> filters = merge(subject.presetFilters(), request.filters());
        List<Tile> pinned = pinnedSponsors(request.size());
        if (pinned.isEmpty()) {
            WarpQuery query = query(
                    ctx.viewer().getUniqueId(),
                    subject.viewerPosition(),
                    resolveSort(request.sort()),
                    request.page(),
                    pageSize(request.size()),
                    filters);
            Page<WarpCard> page = browse.page(query);
            List<Tile> tiles =
                    page.items().stream().map(PlayerWarpBrowseMenu::toTile).toList();
            if (tiles.isEmpty()) {
                return new PagedResult<>(List.of(), 0L, List.of(EMPTY));
            }
            return PagedResult.of(tiles, page.totalCount());
        }
        int effective = Math.max(1, request.size() - pinned.size());
        WarpQuery query = query(
                ctx.viewer().getUniqueId(),
                subject.viewerPosition(),
                resolveSort(request.sort()),
                request.page(),
                pageSize(effective),
                filters);
        Page<WarpCard> page = browse.page(query);
        Set<String> pinnedNames = pinned.stream().map(Tile::name).collect(Collectors.toUnmodifiableSet());
        List<Tile> tiles = page.items().stream()
                .filter(card -> !pinnedNames.contains(card.name()))
                .map(PlayerWarpBrowseMenu::toTile)
                .toList();
        return new PagedResult<>(tiles, reportedTotal(page.totalCount(), effective, request.size()), pinned);
    }

    private List<Tile> pinnedSponsors(int size) {
        if (!sponsorEnabled || sponsorSlots <= 0) {
            return List.of();
        }
        int limit = Math.min(sponsorSlots, size);
        List<WarpCard> sponsors = browse.activeSponsors(limit);
        List<Tile> pinned = new ArrayList<>();
        for (int i = 0; i < sponsors.size() && i < limit; i++) {
            pinned.add(toTile(sponsors.get(i), i));
        }
        return pinned;
    }

    private static long reportedTotal(long realTotal, int effective, int size) {
        if (realTotal <= 0) {
            return 0L;
        }
        long pages = (realTotal + effective - 1) / effective;
        return pages * (long) size;
    }

    private static WarpQuery query(
            UUID viewer, Optional<Position> position, WarpSort sort, int page, int size, Map<String, String> filters) {
        String scope = filters.getOrDefault("scope", "");
        Optional<UUID> owner = presentUuid(filters.get("owner"))
                .or(() -> scope.equals("mine") ? Optional.of(viewer) : Optional.empty());
        Optional<UUID> favouritesOf = presentUuid(filters.get("favouritesOf"))
                .or(() -> scope.equals("favourites") ? Optional.of(viewer) : Optional.empty());
        return new WarpQuery(
                present(filters.get("category")),
                Optional.of(WarpAccess.PUBLIC),
                Optional.empty(),
                owner,
                present(filters.get("search")),
                favouritesOf,
                true,
                sort,
                page,
                size,
                viewer,
                position);
    }

    private Tile tileOf(MenuContext ctx) {
        return ctx.entry(Tile.class);
    }

    private String icon(Tile tile) {
        String token = tile.icon();
        return token != null && !token.isBlank() ? token : FALLBACK_ICON.name();
    }

    private String name(MenuContext ctx) {
        Tile tile = tileOf(ctx);
        if (tile == EMPTY) {
            return resolve(BukkitRefs.toRef(ctx.viewer()), PlayerwarpsMessageKey.PWARP_GUI_BROWSE_EMPTY, Map.of());
        }
        return resolve(
                BukkitRefs.toRef(ctx.viewer()),
                PlayerwarpsMessageKey.PWARP_GUI_BROWSE_ENTRY_NAME,
                Map.of("warp", displayName(tile)));
    }

    private String lore(MenuContext ctx) {
        Tile tile = tileOf(ctx);
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        if (tile == EMPTY) {
            return resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_EMPTY_LORE, Map.of());
        }
        List<String> lines = new ArrayList<>();
        lines.add(
                resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_OWNER, Map.of("owner", tile.ownerName())));
        lines.add(resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_WORLD, Map.of("world", tile.world())));
        if (tile.server() != null) {
            lines.add(resolve(
                    viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_SERVER, Map.of("server", tile.server())));
        }
        lines.add(resolve(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_VISITS,
                Map.of("visits", Long.toString(tile.visits()))));
        lines.add(resolve(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_RATING,
                Map.of("rating", rating(tile.ratingAvg()), "count", Integer.toString(tile.ratingCount()))));
        lines.add(resolve(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_FAVOURITES,
                Map.of("favourites", Integer.toString(tile.favourites()))));
        if (tile.price().signum() > 0) {
            lines.add(resolve(
                    viewer,
                    PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_PRICE,
                    Map.of("amount", tile.price().toPlainString(), "currency", tile.currency())));
        }
        lines.add(resolve(
                viewer,
                PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_ACCESS,
                Map.of("access", tile.access().name().toLowerCase(Locale.ROOT))));
        if (tile.sponsored()) {
            lines.add(resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_SPONSORED, Map.of()));
        }
        lines.add(
                resolve(viewer, PlayerwarpsMessageKey.PWARP_GUI_BROWSE_LORE_CLICK, Map.of("warp", displayName(tile))));
        return String.join("\n", lines);
    }

    private void click(MenuActionContext ctx) {
        Tile tile = ctx.entry(Tile.class);
        if (tile == EMPTY) {
            return;
        }
        openView.accept(ctx.viewer(), PlayerWarpName.of(tile.name()));
    }

    private void teleport(MenuActionContext ctx) {
        Tile tile = ctx.entry(Tile.class);
        if (tile == EMPTY) {
            return;
        }
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        PlayerWarpName name = PlayerWarpName.of(tile.name());
        ctx.player().closeInventory();
        scheduler.async(() -> usePlayerWarp.useFor(viewer, name, Optional.empty()));
    }

    private static Tile toTile(WarpCard card) {
        return toTile(card, Tile.FLOWS);
    }

    private static Tile toTile(WarpCard card, int pinnedSlot) {
        return new Tile(
                card.name(),
                card.displayName(),
                card.ownerName(),
                card.world(),
                card.server(),
                card.icon(),
                card.visits(),
                card.ratingAvg(),
                card.ratingCount(),
                card.favourites(),
                card.price(),
                card.currency(),
                card.access(),
                card.sponsored(),
                pinnedSlot);
    }

    private static String displayName(Tile tile) {
        String display = tile.displayName();
        return display != null && !display.isBlank() ? display : tile.name();
    }

    private static String rating(double average) {
        return Double.toString(Math.round(average * 10.0) / 10.0);
    }

    private static WarpSort resolveSort(String token) {
        if (token.isBlank()) {
            return DEFAULT_SORT;
        }
        try {
            return WarpSort.valueOf(token.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return DEFAULT_SORT;
        }
    }

    private static int pageSize(int size) {
        return Math.min(Math.max(1, size), WarpQuery.MAX_PAGE_SIZE);
    }

    private static Map<String, String> merge(Map<String, String> presets, Map<String, String> live) {
        if (presets.isEmpty()) {
            return live;
        }
        Map<String, String> merged = new HashMap<>(presets);
        merged.putAll(live);
        return merged;
    }

    private static Optional<String> present(@Nullable String value) {
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    private static Optional<UUID> presentUuid(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(value.strip()));
        } catch (IllegalArgumentException notAUuid) {
            return Optional.empty();
        }
    }

    private String resolve(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        return messages.resolve(viewer, key, placeholders);
    }

    public record Subject(Optional<Position> viewerPosition, Map<String, String> presetFilters) {

        public Subject {
            Objects.requireNonNull(viewerPosition, "viewerPosition");
            presetFilters = Map.copyOf(Objects.requireNonNull(presetFilters, "presetFilters"));
        }
    }

    public record Tile(
            String name,
            @Nullable String displayName,
            String ownerName,
            String world,
            @Nullable String server,
            @Nullable String icon,
            long visits,
            double ratingAvg,
            int ratingCount,
            int favourites,
            BigDecimal price,
            String currency,
            WarpAccess access,
            boolean sponsored,
            int pinnedSlot)
            implements PinnedEntry {

        public static final int FLOWS = -1;

        public Tile {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(ownerName, "ownerName");
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(price, "price");
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(access, "access");
        }

        @Override
        public int pinnedSlot() {
            return pinnedSlot;
        }
    }
}
