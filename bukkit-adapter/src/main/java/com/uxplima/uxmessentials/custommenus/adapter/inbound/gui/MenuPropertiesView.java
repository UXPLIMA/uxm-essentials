package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.custommenus.adapter.MenuEditLocks;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService;
import com.uxplima.uxmessentials.custommenus.adapter.MenuEditorService.EditOutcome;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuEditSession;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.DescribedSetting;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuSchema;
import com.uxplima.uxmlib.menu.property.ActionProperty;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.Ref;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class MenuPropertiesView {

    private static final String MODULE = "custommenus";
    private static final String LAYOUT = "menu-properties-editor";
    private static final String TEXT_INPUT_KEY = "editor.text-field";

    private static final List<Integer> PROPERTY_SLOTS = List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25);

    private static final int BACK_SLOT = 49;
    private static final int DELETE_SLOT = 53;

    private static final long MAX_COOLDOWN_MS = 60_000L;
    private static final long MAX_REFRESH_TICKS = 72_000L;

    private static final int SELECTOR_ROWS = 3;
    private static final List<Integer> SELECTOR_SLOTS = List.of(11, 12, 13, 14, 15);
    private static final Material SELECTOR_OPTION_ICON = Material.PAPER;
    private static final Material SELECTOR_FILLER = Material.GRAY_STAINED_GLASS_PANE;

    private final GuiText guiText;
    private final Scheduler scheduler;
    private final Messages messages;
    private final MenuEditorService service;
    private final MenuEditLocks locks;
    private final Function<String, Optional<MenuSpec>> specOf;
    private final Function<String, Optional<OpenCommandSpec>> openCommandFor;
    private final BiConsumer<String, Optional<OpenCommandSpec>> rememberCommand;
    private final MenuRefListEditor refList;
    private final Supplier<MenuSchema> schema;
    private final MenuCommandEditorView commandEditor;
    private final TextInput textInput;
    private final BiConsumer<Player, String> openGrid;
    private final BiConsumer<Player, String> openOverview;
    private final BiConsumer<Player, PlayerRef> openList;
    private final EntityEditorView<MenuTarget> view;

    private final Map<UUID, MenuTarget> openTargets = new ConcurrentHashMap<>();

    public MenuPropertiesView(
            Menus menus,
            GuiText guiText,
            Scheduler scheduler,
            Messages messages,
            MenuEditorService service,
            MenuEditLocks locks,
            Function<String, Optional<MenuSpec>> specOf,
            Function<String, Optional<OpenCommandSpec>> openCommandFor,
            BiConsumer<String, Optional<OpenCommandSpec>> rememberCommand,
            GuiLayouts guiLayouts,
            Supplier<MenuSchema> schema,
            MenuRefListEditor refList,
            MenuCommandEditorView commandEditor,
            TextInput textInput,
            BiConsumer<Player, String> openGrid,
            BiConsumer<Player, String> openOverview,
            BiConsumer<Player, PlayerRef> openList) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.service = Objects.requireNonNull(service, "service");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.specOf = Objects.requireNonNull(specOf, "specOf");
        this.openCommandFor = Objects.requireNonNull(openCommandFor, "openCommandFor");
        this.rememberCommand = Objects.requireNonNull(rememberCommand, "rememberCommand");
        this.refList = Objects.requireNonNull(refList, "refList");
        this.schema = Objects.requireNonNull(schema, "schema");
        this.commandEditor = Objects.requireNonNull(commandEditor, "commandEditor");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        this.openGrid = Objects.requireNonNull(openGrid, "openGrid");
        this.openOverview = Objects.requireNonNull(openOverview, "openOverview");
        this.openList = Objects.requireNonNull(openList, "openList");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        EntityEditorLayout layout = guiLayouts.loadEntityEditor(MODULE, LAYOUT, codeDefault());
        this.view = EntityEditorView.<MenuTarget>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(this::title)
                .valueLore("")
                .backName(CustomMenusMessageKey.MENU_PROPERTIES_BACK.key())
                .properties(target -> DescribedSetting.all(guiText, properties(target)))
                .onBack(player -> backToOverview(player, BukkitRefs.toRef(player)))
                .onDelete(
                        CustomMenusMessageKey.MENU_PROPERTIES_DELETE.key(),
                        CustomMenusMessageKey.MENU_PROPERTIES_DELETE_CONFIRM.key(),
                        this::deleteMenu)
                .deleteLore(CustomMenusMessageKey.MENU_PROPERTIES_DELETE_LORE.key())
                .build();
    }

    public void open(Player player, PlayerRef viewer, String menuId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(menuId, "menuId");
        MenuSpec spec = specOf.apply(menuId).orElse(null);
        if (spec == null) {
            player.sendMessage(guiText.text(viewer, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", menuId)));
            openList.accept(player, viewer);
            return;
        }
        Optional<String> lockedBy = locks.tryAcquire(menuId, viewer.uuid(), viewer.name());
        if (lockedBy.isPresent()) {
            player.sendMessage(
                    guiText.text(viewer, CustomMenusMessageKey.MENU_EDITOR_LOCKED, Map.of("player", lockedBy.get())));
            return;
        }
        MenuTarget target = new MenuTarget(
                menuId, MenuEditSession.from(spec, openCommandFor.apply(menuId).orElse(null)));
        openTargets.put(viewer.uuid(), target);
        view.open(player, target);
    }

    public void reopen(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        MenuTarget target = openTargets.get(viewer.uuid());
        if (target != null) {
            view.open(player, target);
        }
    }

    Optional<EditableProperty> propertyAt(int slot, MenuEditSession session, String menuId) {
        return view.propertyAt(slot, new MenuTarget(menuId, session));
    }

    Optional<MenuEditSession> editSession(UUID viewer) {
        return Optional.ofNullable(openTargets.get(viewer)).map(MenuTarget::session);
    }

    private Component title(Player viewer, MenuTarget target) {
        return guiText.text(viewer, CustomMenusMessageKey.MENU_PROPERTIES_TITLE.key(), Map.of("name", target.menuId()));
    }

    private List<EditableProperty> properties(MenuTarget target) {
        return List.of(
                titleRow(target),
                rowsRow(target),
                inventoryTypeRow(target),
                clickCooldownRow(target),
                chestOnlyRow(target),
                bottomInventoryRow(target),
                openRequirementRow(target),
                openActionsRow(target),
                closeActionsRow(target),
                refreshRow(target),
                refreshIntervalRow(target),
                openCommandRow(target),
                gridRow(target),
                saveRow(target));
    }

    private EditableProperty titleRow(MenuTarget target) {
        return new TextProperty(
                TEXT_INPUT_KEY,
                CustomMenusMessageKey.MENU_PROPERTIES_TITLE_FIELD.key(),
                CustomMenusMessageKey.MENU_PROPERTIES_TITLE_PROMPT.key(),
                Material.NAME_TAG,
                () -> target.session().title(),
                raw -> raw.isBlank() ? Optional.empty() : Optional.of(raw),
                value -> target.session().setTitle(value),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty rowsRow(MenuTarget target) {
        if (target.session().bottomInventory()) {
            return lockedRow(
                    CustomMenusMessageKey.MENU_PROPERTIES_ROWS,
                    Material.LADDER,
                    () -> Long.toString(target.session().rows()));
        }
        return new NumberProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_ROWS.key(),
                Material.LADDER,
                () -> target.session().rows(),
                1,
                1,
                1,
                6,
                value -> target.session().setRows((int) (long) value),
                scheduler);
    }

    private EditableProperty inventoryTypeRow(MenuTarget target) {
        if (target.session().bottomInventory()) {
            return lockedRow(
                    CustomMenusMessageKey.MENU_PROPERTIES_INVENTORY_TYPE,
                    Material.HOPPER,
                    () -> InventoryShape.fromToken(
                                    target.session().inventoryType().orElse(null))
                            .name());
        }
        return new EnumProperty<>(
                CustomMenusMessageKey.MENU_PROPERTIES_INVENTORY_TYPE.key(),
                CustomMenusMessageKey.MENU_PROPERTIES_SELECT_INVENTORY_TYPE.key(),
                Material.HOPPER,
                guiText,
                List.of(InventoryShape.values()),
                () -> InventoryShape.fromToken(target.session().inventoryType().orElse(null)),
                (viewer, shape) -> shape.name(),
                shape -> target.session().setInventoryType(shape.token()),
                SELECTOR_OPTION_ICON,
                SELECTOR_FILLER,
                SELECTOR_SLOTS,
                SELECTOR_ROWS,
                scheduler);
    }

    private EditableProperty clickCooldownRow(MenuTarget target) {
        return new NumberProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_CLICK_COOLDOWN.key(),
                Material.CLOCK,
                () -> target.session().clickCooldownMs(),
                50,
                10,
                0,
                MAX_COOLDOWN_MS,
                value -> target.session().setClickCooldownMs(value),
                scheduler);
    }

    private EditableProperty chestOnlyRow(MenuTarget target) {
        return ToggleProperty.ofBoolean(
                CustomMenusMessageKey.MENU_PROPERTIES_CHEST_ONLY.key(),
                Material.CHEST,
                () -> target.session().chestOnly(),
                this::onOff,
                on -> target.session().setChestOnly(on),
                scheduler);
    }

    private EditableProperty bottomInventoryRow(MenuTarget target) {
        return new MenuNoticeProperty(
                ToggleProperty.ofBoolean(
                        CustomMenusMessageKey.MENU_PROPERTIES_BOTTOM_INVENTORY.key(),
                        Material.LEATHER_CHESTPLATE,
                        () -> target.session().bottomInventory(),
                        this::onOff,
                        on -> target.session().setBottomInventory(on),
                        scheduler),
                viewer -> reportBottomPin(viewer, target));
    }

    private EditableProperty refreshRow(MenuTarget target) {
        return ToggleProperty.ofBoolean(
                CustomMenusMessageKey.MENU_PROPERTIES_REFRESH.key(),
                Material.REPEATER,
                () -> target.session().refresh().enabled(),
                this::onOff,
                on -> target.session().setRefresh(on, target.session().refresh().intervalTicks()),
                scheduler);
    }

    private EditableProperty refreshIntervalRow(MenuTarget target) {
        return new NumberProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_REFRESH_INTERVAL.key(),
                Material.CLOCK,
                () -> target.session().refresh().intervalTicks(),
                20,
                5,
                1,
                MAX_REFRESH_TICKS,
                value -> target.session().setRefresh(target.session().refresh().enabled(), (int) (long) value),
                scheduler);
    }

    private EditableProperty openRequirementRow(MenuTarget target) {
        return new MenuOpenerProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_OPEN_REQUIREMENT,
                Material.COMPARATOR,
                viewer -> Integer.toString(target.session().openRequirement().size()),
                context -> openRefList(
                        context,
                        CustomMenusMessageKey.MENU_PROPERTIES_OPEN_REQUIREMENT_TITLE,
                        schema.get().conditionIds(),
                        () -> target.session().openRequirement(),
                        refs -> target.session().setOpenRequirement(refs)));
    }

    private EditableProperty openActionsRow(MenuTarget target) {
        return new MenuOpenerProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_OPEN_ACTIONS,
                Material.LEVER,
                viewer -> Integer.toString(target.session().openActions().size()),
                context -> openRefList(
                        context,
                        CustomMenusMessageKey.MENU_PROPERTIES_OPEN_ACTIONS_TITLE,
                        schema.get().actionIds(),
                        () -> target.session().openActions(),
                        refs -> target.session().setOpenActions(refs)));
    }

    private EditableProperty closeActionsRow(MenuTarget target) {
        return new MenuOpenerProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_CLOSE_ACTIONS,
                Material.TRIPWIRE_HOOK,
                viewer -> Integer.toString(target.session().closeActions().size()),
                context -> openRefList(
                        context,
                        CustomMenusMessageKey.MENU_PROPERTIES_CLOSE_ACTIONS_TITLE,
                        schema.get().actionIds(),
                        () -> target.session().closeActions(),
                        refs -> target.session().setCloseActions(refs)));
    }

    private void openRefList(
            PropertyClick context,
            MessageKey title,
            List<String> catalogIds,
            Supplier<List<Ref>> current,
            Consumer<List<Ref>> setter) {
        MenuRefListEditor.RefList list =
                new MenuRefListEditor.RefList(title, Map.of(), catalogIds, current, setter, context.reopen());
        refList.open(context, list);
    }

    private EditableProperty openCommandRow(MenuTarget target) {
        return new MenuOpenerProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_OPEN_COMMAND,
                Material.COMMAND_BLOCK,
                viewer -> target.session().command().map(OpenCommandSpec::name).orElse(""),
                context -> commandEditor.open(
                        context.viewer(), BukkitRefs.toRef(context.viewer()), target.session(), target.menuId()));
    }

    private EditableProperty gridRow(MenuTarget target) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_GRID.key(),
                Material.CRAFTING_TABLE,
                MenuPropertiesView::noValue,
                (player, reopen) -> openGrid.accept(player, target.menuId()));
    }

    private EditableProperty saveRow(MenuTarget target) {
        return new ActionProperty(
                CustomMenusMessageKey.MENU_PROPERTIES_SAVE.key(),
                Material.EMERALD,
                MenuPropertiesView::noValue,
                (player, reopen) -> saveMenu(player, target, reopen));
    }

    private void saveMenu(Player player, MenuTarget target, Runnable reopen) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        Optional<OpenCommandSpec> command = target.session().command();
        scheduler.async(() -> {
            EditOutcome outcome = service.saveSession(target.menuId(), target.session(), command.orElse(null));
            scheduler.entity(player, () -> {
                if (outcome == EditOutcome.SAVED) {
                    rememberCommand.accept(target.menuId(), command);
                }
                player.sendMessage(guiText.text(viewer, saveKey(outcome), name(target)));
                reopen.run();
            });
        });
    }

    private void deleteMenu(Player player, MenuTarget target) {
        PlayerRef viewer = BukkitRefs.toRef(player);
        scheduler.async(() -> {
            EditOutcome outcome = service.delete(target.menuId());
            scheduler.entity(player, () -> {
                player.sendMessage(guiText.text(viewer, deleteKey(outcome), name(target)));
                openTargets.remove(viewer.uuid());
                openList.accept(player, viewer);
            });
        });
    }

    private void backToOverview(Player player, PlayerRef viewer) {
        MenuTarget target = openTargets.get(viewer.uuid());
        if (target != null) {
            openOverview.accept(player, target.menuId());
        } else {
            openList.accept(player, viewer);
        }
    }

    private static MessageKey saveKey(EditOutcome outcome) {
        return switch (outcome) {
            case SAVED -> CustomMenusMessageKey.MENU_SAVED;
            case INVALID_REFS -> CustomMenusMessageKey.MENU_SAVE_INVALID;
            default -> CustomMenusMessageKey.MENU_SAVE_FAILED;
        };
    }

    private static MessageKey deleteKey(EditOutcome outcome) {
        return switch (outcome) {
            case DELETED -> CustomMenusMessageKey.MENU_EDITOR_DELETED;
            case SOURCE_MISSING -> CustomMenusMessageKey.MENU_NOT_FOUND;
            default -> CustomMenusMessageKey.MENU_SAVE_FAILED;
        };
    }

    private static Map<String, String> name(MenuTarget target) {
        return Map.of("name", target.menuId(), "missing", "");
    }

    private EditableProperty lockedRow(MessageKey label, Material icon, Supplier<String> value) {
        return new MenuLockedProperty(label, icon, value, this::bottomLockedLore, this::refuseBottomLocked);
    }

    private String bottomLockedLore(Player viewer, String value) {
        return messages.resolve(
                BukkitRefs.toRef(viewer), CustomMenusMessageKey.MENU_PROPERTIES_BOTTOM_LOCKED, Map.of("value", value));
    }

    private void refuseBottomLocked(Player viewer) {
        viewer.sendMessage(guiText.text(
                BukkitRefs.toRef(viewer), CustomMenusMessageKey.MENU_PROPERTIES_BOTTOM_LOCKED_CLICK, Map.of()));
    }

    private void reportBottomPin(Player viewer, MenuTarget target) {
        if (!target.session().bottomInventory()) {
            return;
        }
        viewer.sendMessage(guiText.text(
                BukkitRefs.toRef(viewer),
                CustomMenusMessageKey.MENU_PROPERTIES_BOTTOM_PINNED,
                Map.of("rows", Long.toString(target.session().rows()))));
    }

    private String onOff(Player viewer, boolean on) {
        return messages.resolve(
                BukkitRefs.toRef(viewer),
                on ? CustomMenusMessageKey.MENU_PROPERTIES_VALUE_ON : CustomMenusMessageKey.MENU_PROPERTIES_VALUE_OFF,
                Map.of());
    }

    private static EntityEditorLayout codeDefault() {
        return new EntityEditorLayout(
                6,
                PROPERTY_SLOTS,
                BACK_SLOT,
                OptionalInt.of(DELETE_SLOT),
                Material.FEATHER,
                Material.BARRIER,
                Material.GRAY_STAINED_GLASS_PANE);
    }

    private enum InventoryShape {
        CHEST(null),
        HOPPER("hopper"),
        DROPPER("dropper"),
        DISPENSER("dispenser");

        private final @Nullable String token;

        InventoryShape(@Nullable String token) {
            this.token = token;
        }

        @Nullable String token() {
            return token;
        }

        static InventoryShape fromToken(@Nullable String token) {
            if (token == null) {
                return CHEST;
            }
            for (InventoryShape shape : values()) {
                if (token.equalsIgnoreCase(shape.token)) {
                    return shape;
                }
            }
            return CHEST;
        }
    }

    private record MenuTarget(String menuId, MenuEditSession session) {
        private MenuTarget {
            Objects.requireNonNull(menuId, "menuId");
            Objects.requireNonNull(session, "session");
        }
    }

    private static String noValue(Player viewer) {
        return "";
    }
}
