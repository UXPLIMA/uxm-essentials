package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.custommenus.adapter.MenuEditLocks;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService.EditOutcome;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuEditSession;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.LivePlayers;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.SerializedItems;
import com.uxplima.uxmlib.menu.GridHandlers;
import com.uxplima.uxmlib.menu.GridSpec;
import com.uxplima.uxmlib.menu.GridView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.spec.ClickKind;
import com.uxplima.uxmlib.menu.spec.ClickSpec;
import com.uxplima.uxmlib.menu.spec.ItemDecor;
import com.uxplima.uxmlib.menu.spec.ItemType;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.Ref;
import com.uxplima.uxmlib.menu.spec.SlotSet;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class MenuGridView {

    private static final String DEFAULT_MATERIAL = "STONE";

    private static final int BOTTOM_SLOTS = 36;

    private static final Material EMPTY_ICON = Material.LIGHT_GRAY_STAINED_GLASS_PANE;
    private static final Material BLOCKER_ICON = Material.GRAY_STAINED_GLASS_PANE;
    private static final Material BACK_ICON = Material.FEATHER;
    private static final Material SAVE_ICON = Material.EMERALD;
    private static final Material PREVIEW_ICON = Material.SPYGLASS;
    private static final Material NAV_ICON = Material.ARROW;

    private static final int BACK_COLUMN = 3;

    private static final int PREVIEW_COLUMN = 4;

    private static final int SAVE_COLUMN = 5;

    private final Menus menus;
    private final GuiText guiText;
    private final Scheduler scheduler;
    private final MenuEditorService service;
    private final MenuEditLocks locks;
    private final Function<String, Optional<MenuSpec>> specOf;
    private final BiConsumer<Player, String> onBack;
    private final MenuItemEditorView itemEditor;

    private final Map<UUID, GridEditState> states = new ConcurrentHashMap<>();

    public MenuGridView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            MenuEditorService service,
            MenuEditLocks locks,
            Function<String, Optional<MenuSpec>> specOf,
            BiConsumer<Player, String> onBack,
            MenuItemEditorView itemEditor) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.service = Objects.requireNonNull(service, "service");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.specOf = Objects.requireNonNull(specOf, "specOf");
        this.onBack = Objects.requireNonNull(onBack, "onBack");
        this.itemEditor = Objects.requireNonNull(itemEditor, "itemEditor");
    }

    public void open(Player player, PlayerRef viewer, String menuId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(menuId, "menuId");
        MenuSpec spec = specOf.apply(menuId).orElse(null);
        if (spec == null) {
            player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", menuId)));
            return;
        }
        Optional<String> lockedBy = locks.tryAcquire(menuId, viewer.uuid(), viewer.name());
        if (lockedBy.isPresent()) {
            player.sendMessage(
                    guiText.text(viewer, CustomMenusMessageKey.MENU_EDITOR_LOCKED, Map.of("player", lockedBy.get())));
            return;
        }
        GridEditState state = new GridEditState(menuId, MenuEditSession.from(spec));
        states.put(viewer.uuid(), state);
        showGrid(viewer, state);
    }

    Optional<MenuEditSession> editSession(UUID viewer) {
        return Optional.ofNullable(states.get(viewer)).map(state -> state.session);
    }

    public void reopenGrid(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        GridEditState state = states.get(viewer.uuid());
        if (state != null) {
            showGrid(viewer, state);
        }
    }

    public void captureHeldItem(Player player, PlayerRef viewer, int slot) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        GridEditState state = states.get(viewer.uuid());
        if (state == null) {
            player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_CAPTURE_NO_SESSION));
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_CAPTURE_EMPTY_HAND));
            return;
        }
        int capacity = state.session.rows() * 9 + (state.session.bottomInventory() ? BOTTOM_SLOTS : 0);
        if (slot < 0 || slot >= capacity) {
            player.sendMessage(guiText.text(
                    viewer,
                    CustomMenusMessageKey.MENU_CAPTURE_BAD_SLOT,
                    Map.of("slot", Integer.toString(slot), "max", Integer.toString(capacity))));
            return;
        }
        applyCapture(state, slot, SerializedItems.encode(hand));
        player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_CAPTURE_CAPTURED, slot(slot)));
        showGrid(viewer, state);
    }

    private void applyCapture(GridEditState state, int slot, String token) {
        String id = idAt(state.session, slot);
        if (id != null) {
            state.session.setMaterial(id, token);
        } else {
            state.session.addItem(freshId(state.session), capturedItem(slot, token));
        }
    }

    private void showGrid(PlayerRef viewer, GridEditState state) {
        GridSpec spec = new GridSpec(
                guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_TITLE, titlePlaceholders(state)),
                state.session.rows(),
                () -> contentOf(state),
                emptyIcon(viewer),
                ItemBuilder.of(BLOCKER_ICON).name(Component.empty()).build(),
                icon(viewer, NAV_ICON, GuiMessageKey.PAGE_PREVIOUS),
                icon(viewer, NAV_ICON, GuiMessageKey.PAGE_NEXT),
                controls(viewer, state));
        GridHandlers handlers = new GridHandlers(
                (view, player, menuSlot, filled, kind) -> onSlot(viewer, state, view, player, menuSlot, filled, kind),
                (view, player, menuSlot, item) -> onCapture(state, view, menuSlot, item));
        LivePlayers.of(viewer).ifPresent(live -> menus.openGrid(live, spec, handlers));
    }

    private Map<String, String> titlePlaceholders(GridEditState state) {
        return Map.of("name", state.menuId, "rows", Integer.toString(state.session.rows()));
    }

    private List<GridSpec.Control> controls(PlayerRef viewer, GridEditState state) {
        return List.of(
                new GridSpec.Control(
                        BACK_COLUMN,
                        icon(viewer, BACK_ICON, CustomMenusMessageKey.MENU_GRID_BACK),
                        player -> onBack.accept(player, state.menuId)),
                new GridSpec.Control(
                        PREVIEW_COLUMN,
                        icon(viewer, PREVIEW_ICON, CustomMenusMessageKey.MENU_GRID_PREVIEW),
                        player -> preview(player, state)),
                new GridSpec.Control(
                        SAVE_COLUMN,
                        icon(viewer, SAVE_ICON, CustomMenusMessageKey.MENU_GRID_SAVE),
                        player -> saveGrid(player, viewer, state)));
    }

    private void preview(Player viewer, GridEditState state) {
        menus.openPreview(viewer, state.session.toSpec(), () -> reopenGrid(BukkitRefs.toRef(viewer)));
    }

    private Map<Integer, MenuItemSpec> contentOf(GridEditState state) {
        Map<Integer, MenuItemSpec> content = new LinkedHashMap<>();
        for (Map.Entry<String, MenuItemSpec> entry : state.session.items().entrySet()) {
            for (int slot : entry.getValue().slots().slots()) {
                content.putIfAbsent(slot, entry.getValue());
            }
        }
        if (state.selected != null && content.containsKey(state.selected)) {
            content.put(state.selected, withGlow(content.get(state.selected)));
        }
        content.replaceAll((slot, item) -> withHint(item));
        return content;
    }

    private void onSlot(
            PlayerRef viewer,
            GridEditState state,
            GridView view,
            Player player,
            int menuSlot,
            boolean filled,
            ClickKind kind) {
        if (state.selected != null) {
            drop(viewer, state, view, player, menuSlot);
            return;
        }
        if (kind == ClickKind.SHIFT_LEFT || kind == ClickKind.SHIFT_RIGHT) {
            if (filled) {
                promptClear(viewer, state, player, menuSlot);
            }
            return;
        }
        if (kind == ClickKind.RIGHT) {
            if (filled) {
                pickUp(viewer, state, view, player, menuSlot);
            }
            return;
        }
        if (filled) {
            openSlotEditor(viewer, state, player, menuSlot);
        } else {
            addDefault(viewer, state, view, player, menuSlot);
        }
    }

    private void onCapture(GridEditState state, GridView view, int menuSlot, ItemStack item) {
        if (item.getType().isAir()) {
            return;
        }
        applyCapture(state, menuSlot, SerializedItems.encode(item));
        view.reRender();
    }

    private void pickUp(PlayerRef viewer, GridEditState state, GridView view, Player player, int menuSlot) {
        state.selected = menuSlot;
        player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_SELECTED, slot(menuSlot)));
        view.reRender();
    }

    private void drop(PlayerRef viewer, GridEditState state, GridView view, Player player, int target) {
        int from = state.selected == null ? target : state.selected;
        state.selected = null;
        if (from != target) {
            moveOrSwap(state, from, target);
            player.sendMessage(guiText.text(
                    viewer,
                    CustomMenusMessageKey.MENU_GRID_MOVED,
                    Map.of("from", Integer.toString(from), "to", Integer.toString(target))));
        }
        view.reRender();
    }

    private void moveOrSwap(GridEditState state, int from, int target) {
        String fromId = idAt(state.session, from);
        if (fromId == null) {
            return;
        }
        String targetId = idAt(state.session, target);
        state.session.moveItem(fromId, new SlotSet(List.of(target)));
        if (targetId != null && !targetId.equals(fromId)) {
            state.session.moveItem(targetId, new SlotSet(List.of(from)));
        }
    }

    private void addDefault(PlayerRef viewer, GridEditState state, GridView view, Player player, int menuSlot) {
        String id = freshId(state.session);
        state.session.addItem(id, defaultItem(menuSlot));
        player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_ADDED, slot(menuSlot)));
        view.reRender();
        openSlotEditor(viewer, state, player, menuSlot);
    }

    private void promptClear(PlayerRef viewer, GridEditState state, Player player, int menuSlot) {
        String id = idAt(state.session, menuSlot);
        if (id == null) {
            return;
        }
        menus.confirm(
                player,
                guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_CLEAR_CONFIRM, slot(menuSlot)),
                () -> confirmClear(viewer, state, player, id, menuSlot),
                () -> showGrid(viewer, state));
    }

    private void confirmClear(PlayerRef viewer, GridEditState state, Player player, String id, int menuSlot) {
        state.session.removeItem(id);
        player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_CLEARED, slot(menuSlot)));
        showGrid(viewer, state);
    }

    private void openSlotEditor(PlayerRef viewer, GridEditState state, Player player, int menuSlot) {
        String id = idAt(state.session, menuSlot);
        if (id != null) {
            itemEditor.open(player, viewer, state.session, id);
        }
    }

    private void saveGrid(Player player, PlayerRef viewer, GridEditState state) {
        scheduler.async(() -> {
            EditOutcome outcome = service.saveSession(state.menuId, state.session);
            scheduler.onEntity(
                    viewer,
                    () -> player.sendMessage(
                            guiText.text(viewer, saveKey(outcome), Map.of("name", state.menuId, "missing", ""))));
        });
    }

    private static MessageKey saveKey(EditOutcome outcome) {
        return switch (outcome) {
            case SAVED -> CustomMenusMessageKey.MENU_SAVED;
            case INVALID_REFS -> CustomMenusMessageKey.MENU_SAVE_INVALID;
            default -> CustomMenusMessageKey.MENU_SAVE_FAILED;
        };
    }

    private static @Nullable String idAt(MenuEditSession session, int slot) {
        for (Map.Entry<String, MenuItemSpec> entry : session.items().entrySet()) {
            if (entry.getValue().slots().slots().contains(slot)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static String freshId(MenuEditSession session) {
        int n = 1;
        while (session.item("item-" + n).isPresent()) {
            n++;
        }
        return "item-" + n;
    }

    private static MenuItemSpec defaultItem(int menuSlot) {
        return new MenuItemSpec(
                new SlotSet(List.of(menuSlot)),
                0,
                DEFAULT_MATERIAL,
                "",
                List.of(),
                new ItemDecor(1, Optional.empty(), false, List.of()),
                List.<Ref>of(),
                new ClickSpec(Map.of(), Map.of()),
                false,
                Optional.empty(),
                ItemType.NONE);
    }

    private static MenuItemSpec capturedItem(int menuSlot, String material) {
        return defaultItem(menuSlot).withMaterial(material);
    }

    private static MenuItemSpec withHint(MenuItemSpec item) {
        List<String> lore = new java.util.ArrayList<>(item.lore());
        lore.add("");
        lore.add("@" + CustomMenusMessageKey.MENU_GRID_FILLED_LORE.key());
        return item.withLore(lore);
    }

    private static MenuItemSpec withGlow(MenuItemSpec item) {
        return item.withDecor(item.decor().withGlow(true));
    }

    private ItemStack icon(PlayerRef viewer, Material material, MessageKey name) {
        return ItemBuilder.of(material).name(guiText.text(viewer, name)).build();
    }

    private ItemStack emptyIcon(PlayerRef viewer) {
        return ItemBuilder.of(EMPTY_ICON)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_EMPTY),
                        guiText.text(viewer, CustomMenusMessageKey.MENU_GRID_EMPTY_LORE)))
                .build();
    }

    private static Map<String, String> slot(int menuSlot) {
        return Map.of("slot", Integer.toString(menuSlot));
    }

    private static final class GridEditState {
        private final String menuId;
        private final MenuEditSession session;
        private @Nullable Integer selected;

        private GridEditState(String menuId, MenuEditSession session) {
            this.menuId = menuId;
            this.session = session;
        }
    }
}
