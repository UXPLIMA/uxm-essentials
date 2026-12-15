package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.custommenus.adapter.MenuEditLocks;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService.EditOutcome;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EditorLayoutDefaults;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListLayout;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.EntityListView;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.Tiles;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.ActionProperty;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuEditorView {

    private static final String MODULE = "custommenus";
    private static final String LIST_LAYOUT = "menu-editor-list";
    private static final String OVERVIEW_LAYOUT = "menu-editor";

    private static final String CREATE_INPUT_KEY = "custommenus.editor-create";
    private static final String DUPLICATE_INPUT_KEY = "custommenus.editor-duplicate";
    private static final String RENAME_INPUT_KEY = "custommenus.editor-rename";

    private static final int CREATE_SLOT = 45;

    private static final List<Integer> OVERVIEW_PROPERTY_SLOTS = List.of(10, 12, 14, 16, 18);

    private static final int OVERVIEW_BACK_SLOT = 22;
    private static final int OVERVIEW_DELETE_SLOT = 26;

    private final GuiText guiText;
    private final Scheduler scheduler;
    private final MenuEditorService service;
    private final MenuEditLocks locks;
    private final Function<String, Optional<MenuSpec>> specOf;
    private final TextInput textInput;
    private final BiConsumer<Player, String> openGrid;
    private final BiConsumer<Player, String> openProperties;
    private final EntityListView<String> list;
    private final EntityEditorView<String> overview;

    public MenuEditorView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            MenuEditorService service,
            MenuEditLocks locks,
            Supplier<List<String>> menuNames,
            Function<String, Optional<MenuSpec>> specOf,
            GuiLayouts guiLayouts,
            TextInput textInput,
            BiConsumer<Player, String> openGrid,
            BiConsumer<Player, String> openProperties,
            HubTrail hubTrail) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.service = Objects.requireNonNull(service, "service");
        this.locks = Objects.requireNonNull(locks, "locks");
        Objects.requireNonNull(menuNames, "menuNames");
        this.specOf = Objects.requireNonNull(specOf, "specOf");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.openGrid = Objects.requireNonNull(openGrid, "openGrid");
        this.openProperties = Objects.requireNonNull(openProperties, "openProperties");
        Objects.requireNonNull(guiLayouts, "guiLayouts");

        EntityEditorLayout overviewLayout = guiLayouts.loadEntityEditor(
                MODULE,
                OVERVIEW_LAYOUT,
                EditorLayoutDefaults.withDelete(OVERVIEW_PROPERTY_SLOTS, OVERVIEW_BACK_SLOT, OVERVIEW_DELETE_SLOT));
        this.overview = EntityEditorView.<String>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(overviewLayout)
                .title((viewer, id) -> overviewTitle(BukkitRefs.toRef(viewer), id))
                .valueLore("")
                .backName(CustomMenusMessageKey.MENU_EDITOR_OVERVIEW_BACK.key())
                .properties(id -> DescribedSetting.all(guiText, overviewProperties(id)))
                .onBack(player -> openList(player, BukkitRefs.toRef(player)))
                .onDelete(
                        CustomMenusMessageKey.MENU_EDITOR_DELETE.key(),
                        CustomMenusMessageKey.MENU_EDITOR_DELETE_CONFIRM.key(),
                        this::deleteMenu)
                .deleteLore(CustomMenusMessageKey.MENU_EDITOR_DELETE_LORE.key())
                .build();

        EntityListLayout listLayout = guiLayouts.loadEntityList(
                MODULE, LIST_LAYOUT, EntityListLayout.withCreate(Material.CHEST, CREATE_SLOT, Material.LIME_DYE));
        this.list = EntityListView.<String>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(listLayout)
                .title(CustomMenusMessageKey.MENU_EDITOR_TITLE)
                .hubEntry(Objects.requireNonNull(hubTrail, "hubTrail"), "custommenus")
                .emptyTitle(CustomMenusMessageKey.MENU_EDITOR_EMPTY_TITLE)
                .navNames(
                        com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey.PAGE_PREVIOUS,
                        com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey.PAGE_NEXT)
                .entities(menuNames)
                .iconRenderer(this::listIcon)
                .onSelect((player, id) -> overview.open(player, id))
                .emptyTile(CustomMenusMessageKey.MENU_EDITOR_EMPTY_NAME, CustomMenusMessageKey.MENU_EDITOR_EMPTY_LORE)
                .onCreate(
                        CustomMenusMessageKey.MENU_EDITOR_CREATE,
                        CustomMenusMessageKey.MENU_EDITOR_CREATE_LORE,
                        this::promptCreate)
                .build();
    }

    public void open(Player player, PlayerRef viewer) {
        locks.release(viewer.uuid());
        list.open(player, viewer);
    }

    private void openList(Player player, PlayerRef viewer) {
        locks.release(viewer.uuid());
        list.open(player, viewer);
    }

    public EntityListView<String> list() {
        return list;
    }

    public EntityEditorView<String> overview() {
        return overview;
    }

    private ItemStack listIcon(PlayerRef viewer, String id, int position) {
        MenuSpec spec = specOf.apply(id).orElse(null);
        Map<String, String> placeholders = Map.of(
                "name",
                id,
                "title",
                plainTitle(spec),
                "rows",
                spec == null ? "0" : Integer.toString(spec.rows()),
                "items",
                spec == null ? "0" : Integer.toString(spec.items().size()));
        return ItemBuilder.of(Material.CHEST)
                .name(Tiles.blankName())
                .lore(Tiles.titled(
                        guiText.text(viewer, CustomMenusMessageKey.MENU_EDITOR_ENTRY_NAME, placeholders),
                        guiText.text(viewer, CustomMenusMessageKey.MENU_EDITOR_ENTRY_LORE, placeholders),
                        position))
                .build();
    }

    private void promptCreate(Player player) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        textInput.prompt(
                player,
                InputRequest.of(CREATE_INPUT_KEY, CustomMenusMessageKey.MENU_EDITOR_CREATE_PROMPT.key()),
                text -> applyCreate(player, viewer, text),
                () -> list.open(player, viewer));
    }

    void applyCreate(Player player, PlayerRef viewer, String text) {
        if (text.isBlank()) {
            list.open(player, viewer);
            return;
        }
        String name = text.strip();
        scheduler.async(() -> {
            EditOutcome outcome = service.createBlank(name);
            scheduler.onEntity(viewer, () -> {
                feedback(player, viewer, outcome, name, name);
                if (outcome == EditOutcome.CREATED) {
                    openProperties.accept(player, name);
                } else {
                    list.open(player, viewer);
                }
            });
        });
    }

    private net.kyori.adventure.text.Component overviewTitle(PlayerRef viewer, String id) {
        MenuSpec spec = specOf.apply(id).orElse(null);
        return guiText.text(
                viewer,
                CustomMenusMessageKey.MENU_EDITOR_OVERVIEW_TITLE,
                Map.of(
                        "name", id,
                        "rows", spec == null ? "0" : Integer.toString(spec.rows()),
                        "items",
                                spec == null
                                        ? "0"
                                        : Integer.toString(spec.items().size())));
    }

    private List<EditableProperty> overviewProperties(String id) {
        return List.of(saveButton(id), duplicateButton(id), renameButton(id), gridButton(id), propertiesButton(id));
    }

    private EditableProperty saveButton(String id) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_EDITOR_SAVE.key(),
                Material.EMERALD,
                MenuEditorView::noValue,
                (player, reopen) -> saveMenu(player, id, reopen));
    }

    private EditableProperty duplicateButton(String id) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_EDITOR_DUPLICATE.key(),
                Material.BOOK,
                MenuEditorView::noValue,
                (player, reopen) -> promptDuplicate(player, id, reopen));
    }

    private EditableProperty renameButton(String id) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_EDITOR_RENAME.key(),
                Material.NAME_TAG,
                MenuEditorView::noValue,
                (player, reopen) -> promptRename(player, id, reopen));
    }

    private EditableProperty gridButton(String id) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_EDITOR_GRID.key(),
                Material.CRAFTING_TABLE,
                MenuEditorView::noValue,
                (player, reopen) -> openGrid.accept(player, id));
    }

    private EditableProperty propertiesButton(String id) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_EDITOR_PROPERTIES.key(),
                Material.COMPARATOR,
                MenuEditorView::noValue,
                (player, reopen) -> openProperties.accept(player, id));
    }

    private void saveMenu(Player player, String id, Runnable reopen) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        scheduler.async(() -> {
            EditOutcome outcome = service.save(id);
            scheduler.onEntity(viewer, () -> {
                feedback(player, viewer, outcome, id, id);
                reopen.run();
            });
        });
    }

    private void promptDuplicate(Player player, String id, Runnable reopen) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        textInput.prompt(
                player,
                InputRequest.of(DUPLICATE_INPUT_KEY, CustomMenusMessageKey.MENU_EDITOR_DUPLICATE_PROMPT.key(), id(id)),
                text -> applyDuplicate(player, viewer, id, text),
                reopen);
    }

    void applyDuplicate(Player player, PlayerRef viewer, String from, String text) {
        if (text.isBlank()) {
            overview.open(player, from);
            return;
        }
        String to = text.strip();
        scheduler.async(() -> {
            EditOutcome outcome = service.duplicate(from, to);
            scheduler.onEntity(viewer, () -> {
                feedback(player, viewer, outcome, from, to);
                overview.open(player, outcome == EditOutcome.DUPLICATED ? to : from);
            });
        });
    }

    private void promptRename(Player player, String id, Runnable reopen) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        textInput.prompt(
                player,
                InputRequest.of(RENAME_INPUT_KEY, CustomMenusMessageKey.MENU_EDITOR_RENAME_PROMPT.key(), id(id)),
                text -> applyRename(player, viewer, id, text),
                reopen);
    }

    void applyRename(Player player, PlayerRef viewer, String from, String text) {
        if (text.isBlank()) {
            overview.open(player, from);
            return;
        }
        String to = text.strip();
        scheduler.async(() -> {
            EditOutcome outcome = service.rename(from, to);
            scheduler.onEntity(viewer, () -> {
                feedback(player, viewer, outcome, from, to);
                if (outcome == EditOutcome.RENAMED) {
                    overview.open(player, to);
                } else {
                    overview.open(player, from);
                }
            });
        });
    }

    private void deleteMenu(Player player, String id) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        scheduler.async(() -> {
            EditOutcome outcome = service.delete(id);
            scheduler.onEntity(viewer, () -> {
                feedback(player, viewer, outcome, id, id);
                list.open(player, viewer);
            });
        });
    }

    private void feedback(Player player, PlayerRef viewer, EditOutcome outcome, String from, String to) {
        Map<String, String> placeholders = Map.of("name", to, "from", from, "to", to, "missing", "");
        player.sendMessage(guiText.text(viewer, messageKey(outcome), placeholders));
    }

    private static MessageKey messageKey(EditOutcome outcome) {
        return switch (outcome) {
            case CREATED -> CustomMenusMessageKey.MENU_EDITOR_CREATED;
            case DUPLICATED -> CustomMenusMessageKey.MENU_EDITOR_DUPLICATED;
            case RENAMED -> CustomMenusMessageKey.MENU_EDITOR_RENAMED;
            case DELETED -> CustomMenusMessageKey.MENU_EDITOR_DELETED;
            case SAVED -> CustomMenusMessageKey.MENU_SAVED;
            case NAME_INVALID -> CustomMenusMessageKey.MENU_EDITOR_NAME_INVALID;
            case NAME_RESERVED -> CustomMenusMessageKey.MENU_EDITOR_NAME_RESERVED;
            case NAME_TAKEN -> CustomMenusMessageKey.MENU_EDITOR_NAME_TAKEN;
            case SOURCE_MISSING -> CustomMenusMessageKey.MENU_NOT_FOUND;
            case INVALID_REFS -> CustomMenusMessageKey.MENU_SAVE_INVALID;
            case IO_ERROR -> CustomMenusMessageKey.MENU_SAVE_FAILED;
        };
    }

    private static Map<String, String> id(String id) {
        return Map.of("name", id);
    }

    private static String plainTitle(@org.jspecify.annotations.Nullable MenuSpec spec) {
        return spec == null ? "" : MiniMessage.miniMessage().stripTags(spec.title());
    }

    private static String noValue(Player viewer) {
        return "";
    }
}
