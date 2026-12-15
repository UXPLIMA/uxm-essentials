package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.homes.adapter.outbound.SafeLocationGuard;
import com.uxplima.uxmessentials.homes.application.CreateHomeAtSlot;
import com.uxplima.uxmessentials.homes.application.HomeQuota;
import com.uxplima.uxmessentials.homes.application.ListHomes;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeLabel;
import com.uxplima.uxmessentials.homes.domain.HomeLimit;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.MenuText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HomeListMenu {

    public static final String SPEC_ID = "home-list";

    private static final String SPEC_RESOURCE = "modules/homes/gui/home-list.conf";
    private static final String BYPASS_UNSAFE_PERMISSION = DestinationPermissions.HOME_BYPASS_UNSAFE;

    private final Menus menus;
    private final Messages messages;
    private final Notifier notifier;
    private final Permissions permissions;
    private final Scheduler scheduler;
    private final ListHomes listHomes;
    private final HomeQuota quota;
    private final CreateHomeAtSlot createHome;
    private final SafeLocationGuard safeGuard;
    private final ClaimService claimService;
    private final HomeListLayout layout;
    private final int unlimitedMax;
    private final DateTimeFormatter dateFormat;
    private final OpenAction openAction;
    private final String localServer;

    public HomeListMenu(
            Menus menus,
            Messages messages,
            Notifier notifier,
            Permissions permissions,
            Scheduler scheduler,
            ListHomes listHomes,
            HomeQuota quota,
            CreateHomeAtSlot createHome,
            SafeLocationGuard safeGuard,
            ClaimService claimService,
            HomeListLayout layout,
            int unlimitedMax,
            DateTimeFormatter dateFormat,
            OpenAction openAction,
            String localServer) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.listHomes = Objects.requireNonNull(listHomes, "listHomes");
        this.quota = Objects.requireNonNull(quota, "quota");
        this.createHome = Objects.requireNonNull(createHome, "createHome");
        this.safeGuard = Objects.requireNonNull(safeGuard, "safeGuard");
        this.claimService = Objects.requireNonNull(claimService, "claimService");
        this.layout = Objects.requireNonNull(layout, "layout");
        if (unlimitedMax < 1) {
            throw new IllegalArgumentException("unlimitedMax must be >= 1, was " + unlimitedMax);
        }
        this.unlimitedMax = unlimitedMax;
        this.dateFormat = Objects.requireNonNull(dateFormat, "dateFormat");
        this.openAction = Objects.requireNonNull(openAction, "openAction");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    public void register(MenuBindings bindings, Path dataFolder, Logger log) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        bindings.list("home:slots", this::slots);
        MenuText.text(bindings, "home_icon", this::icon);
        MenuText.markup(bindings, "home_cell_name", this::cellName);
        MenuText.markup(bindings, "home_cell_lore", this::cellLore);
        bindings.action("homes:open-slot", this::openSlot);
        menus.registerSpec(SPEC_ID, MenuSpecs.loadOrBundled(SPEC_RESOURCE, dataFolder, 3, EngineLog.of(log)));
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        menus.open(viewer, SPEC_ID, null);
    }

    private List<HomeCell> slots(MenuContext ctx) {
        PlayerRef viewer = BukkitRefs.toRef(ctx.viewer());
        Map<Integer, Home> bySlot = bySlot(viewer);
        int maxSlots = maxSlots(viewer);
        int used = bySlot.size();
        List<HomeCell> out = new ArrayList<>(maxSlots);
        for (int index = 0; index < maxSlots; index++) {
            out.add(new HomeCell(index, bySlot.get(index), used, maxSlots));
        }
        return out;
    }

    private String icon(MenuContext ctx) {
        HomeCell cell = ctx.entry(HomeCell.class);
        Home home = cell.home();
        if (home == null) {
            return layout.emptyIcon().name();
        }
        return HomeIconResolver.resolve(home.icon(), layout.fallbackIcon()).name();
    }

    private String cellName(MenuContext ctx) {
        HomeCell cell = ctx.entry(HomeCell.class);
        Home home = cell.home();
        if (home == null) {
            return messages.resolve(BukkitRefs.toRef(ctx.viewer()), HomesMessageKey.HOME_MENU_EMPTY_NAME, Map.of());
        }
        return messages.resolve(BukkitRefs.toRef(ctx.viewer()), HomesMessageKey.HOME_MENU_DEFAULT_NAME, nameOf(home));
    }

    private String cellLore(MenuContext ctx) {
        HomeCell cell = ctx.entry(HomeCell.class);
        Home home = cell.home();
        if (home == null) {
            return messages.resolve(
                    BukkitRefs.toRef(ctx.viewer()),
                    HomesMessageKey.HOME_MENU_EMPTY_LORE,
                    Map.of("used", Integer.toString(cell.used()), "limit", Integer.toString(cell.maxSlots())));
        }
        return messages.resolve(
                BukkitRefs.toRef(ctx.viewer()), HomesMessageKey.HOME_MENU_FILLED_LORE, filledLore(home));
    }

    private void openSlot(MenuActionContext ctx) {
        HomeCell cell = ctx.entry(HomeCell.class);
        Home home = cell.home();
        if (home != null) {
            openAction.open(ctx.viewer(), home);
            return;
        }
        create(ctx.player(), BukkitRefs.toRef(ctx.viewer()), cell.index());
    }

    private void create(Player player, PlayerRef viewer, int slotIndex) {
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
        com.uxplima.uxmessentials.homes.domain.HomeSlot slot =
                com.uxplima.uxmessentials.homes.domain.HomeSlot.of(slotIndex);
        scheduler.onRegion(at, () -> {
            if (safeGuard.blockUnsafe() && !hasUnsafeBypass(viewer) && safeGuard.isUnsafe(at)) {
                rejectCreate(player, HomesMessageKey.HOME_UNSAFE_LOCATION);
                return;
            }
            ClaimDecision decision = claimService.canPlace(viewer, at);
            if (!decision.allowed()) {
                rejectCreate(player, claimMessageKey(decision));
                return;
            }
            scheduler.async(() -> {
                createHome.create(viewer, slot, at);
                scheduler.onEntity(viewer, () -> open(player));
            });
        });
    }

    private void rejectCreate(Player viewer, MessageKey key) {
        scheduler.onEntity(BukkitRefs.toRef(viewer), () -> {
            notifier.send(BukkitRefs.toRef(viewer), key);
            open(viewer);
        });
    }

    private boolean hasUnsafeBypass(PlayerRef viewer) {
        return permissions.has(viewer, BYPASS_UNSAFE_PERMISSION);
    }

    private static HomesMessageKey claimMessageKey(ClaimDecision decision) {
        return switch (decision) {
            case DENIED_FOREIGN -> HomesMessageKey.HOME_CLAIM_FOREIGN;
            case DENIED_REQUIRED -> HomesMessageKey.HOME_CLAIM_REQUIRED;
            case DENIED_TOO_CLOSE -> HomesMessageKey.HOME_CLAIM_TOO_CLOSE;
            case DENIED_ACCESS -> HomesMessageKey.HOME_CLAIM_ACCESS_DENIED;
            case ALLOWED -> throw new IllegalArgumentException("ALLOWED is not a denial");
        };
    }

    private Map<Integer, Home> bySlot(PlayerRef viewer) {
        Map<Integer, Home> bySlot = new HashMap<>();
        for (Home home : listHomes.homesOf(viewer)) {
            bySlot.put(home.slot().index(), home);
        }
        return bySlot;
    }

    private int maxSlots(PlayerRef viewer) {
        HomeLimit limit = quota.resolve(viewer);
        return Math.min(limit.maxSlots(unlimitedMax), unlimitedMax);
    }

    private Map<String, String> nameOf(Home home) {
        String label = home.label()
                .map(HomeLabel::value)
                .orElseGet(() -> Integer.toString(home.slot().displayNumber()));
        return Map.of("home", label, "slot", Integer.toString(home.slot().displayNumber()));
    }

    private Map<String, String> filledLore(Home home) {
        return Map.of(
                "world", home.location().world().name(),
                "server", home.knownServer().orElse(localServer),
                "x", Integer.toString(home.location().blockX()),
                "y", Integer.toString(home.location().blockY()),
                "z", Integer.toString(home.location().blockZ()),
                "created", dateFormat.format(home.createdAt()));
    }

    @FunctionalInterface
    public interface OpenAction {
        void open(Player viewer, Home home);
    }

    public record HomeCell(int index, @Nullable Home home, int used, int maxSlots) {

        public HomeCell {
            if (index < 0) {
                throw new IllegalArgumentException("slot index must be >= 0: " + index);
            }
        }
    }
}
