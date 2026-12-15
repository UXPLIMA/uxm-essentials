package com.uxplima.uxmessentials.custommenus.adapter.inbound.gui;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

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
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.EntityEditorView;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuCommandEditorView {

    private static final String MODULE = "custommenus";
    private static final String LAYOUT = "menu-command-editor";
    private static final String TEXT_INPUT_KEY = "editor.text-field";
    private static final String LIST_INPUT_KEY = "editor.list-entry";

    private static final Pattern COMMAND_WORD = Pattern.compile("[\\p{L}\\p{N}_-]+");

    private static final List<Integer> PROPERTY_SLOTS = List.of(10, 11, 12, 13, 14, 15, 16);

    private static final int BACK_SLOT = 22;

    private final GuiText guiText;

    private final Supplier<Theme> theme;

    private final Scheduler scheduler;
    private final Messages messages;
    private final TextInput textInput;
    private final ListPropertyLayout aliasLayout;
    private final EntityEditorView<CommandTarget> view;

    public MenuCommandEditorView(
            Menus menus,
            GuiText guiText,
            Supplier<Theme> theme,
            Scheduler scheduler,
            Messages messages,
            TextInput textInput,
            GuiLayouts guiLayouts,
            BiConsumer<Player, PlayerRef> onBack) {
        Objects.requireNonNull(menus, "menus");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
        this.theme = Objects.requireNonNull(theme, "theme");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.textInput = Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(onBack, "onBack");
        this.aliasLayout = defaultAliasLayout();
        EntityEditorLayout layout = guiLayouts.loadEntityEditor(MODULE, LAYOUT, codeDefault());
        this.view = EntityEditorView.<CommandTarget>builder()
                .menus(menus)
                .guiText(guiText)
                .layout(layout)
                .title(this::title)
                .valueLore("")
                .backName(CustomMenusMessageKey.MENU_COMMAND_BACK.key())
                .properties(target -> DescribedSetting.all(guiText, properties(target)))
                .onBack(player -> onBack.accept(player, BukkitRefs.toRef(player)))
                .build();
    }

    void open(Player player, PlayerRef viewer, MenuEditSession session, String menuId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(menuId, "menuId");
        view.open(player, new CommandTarget(session, menuId));
    }

    Optional<EditableProperty> propertyAt(int slot, MenuEditSession session, String menuId) {
        return view.propertyAt(slot, new CommandTarget(session, menuId));
    }

    private Component title(Player viewer, CommandTarget target) {
        return guiText.text(viewer, CustomMenusMessageKey.MENU_COMMAND_TITLE.key(), Map.of("name", target.menuId()));
    }

    private List<EditableProperty> properties(CommandTarget target) {
        return List.of(
                enabledRow(target),
                nameRow(target),
                aliasesRow(target),
                permissionRow(target),
                denyMessageRow(target),
                consoleRow(target),
                usageRow(target));
    }

    private EditableProperty enabledRow(CommandTarget target) {
        return ToggleProperty.ofBoolean(
                CustomMenusMessageKey.MENU_COMMAND_ENABLED.key(),
                Material.COMMAND_BLOCK,
                () -> target.session().command().isPresent(),
                this::onOff,
                on -> target.session().setCommand(on ? seed(target) : null),
                scheduler);
    }

    private EditableProperty nameRow(CommandTarget target) {
        return new TextProperty(
                TEXT_INPUT_KEY,
                CustomMenusMessageKey.MENU_COMMAND_NAME.key(),
                CustomMenusMessageKey.MENU_COMMAND_NAME_PROMPT.key(),
                Material.NAME_TAG,
                () -> command(target).map(OpenCommandSpec::name).orElse(""),
                MenuCommandEditorView::validateName,
                value -> apply(target, command -> command.withName(value)),
                textInput::prompt,
                scheduler);
    }

    private EditableProperty aliasesRow(CommandTarget target) {
        return new ListProperty(
                LIST_INPUT_KEY,
                CustomMenusMessageKey.MENU_COMMAND_ALIASES.key(),
                Material.PAPER,
                guiText,
                theme,
                () -> command(target).map(OpenCommandSpec::aliases).orElseGet(List::of),
                aliases -> apply(target, command -> command.withAliases(aliases)),
                new ListPropertyText(
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_TITLE.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_ENTRY_NAME.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_ENTRY_HINTS.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_ADD.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_ADD_PROMPT.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_EDIT_PROMPT.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_REMOVE_CONFIRM.key(),
                        CustomMenusMessageKey.MENU_COMMAND_ALIASES_BACK.key(),
                        SharedMessageKey.EDITOR_VALUE_NONE.key(),
                        ""),
                aliasLayout,
                textInput::prompt,
                scheduler);
    }

    private EditableProperty permissionRow(CommandTarget target) {
        return optionalTextRow(
                target,
                CustomMenusMessageKey.MENU_COMMAND_PERMISSION,
                CustomMenusMessageKey.MENU_COMMAND_PERMISSION_PROMPT,
                Material.TRIPWIRE_HOOK,
                () -> command(target).flatMap(OpenCommandSpec::permission).orElse(""),
                (command, value) -> command.withPermission(value));
    }

    private EditableProperty denyMessageRow(CommandTarget target) {
        return optionalTextRow(
                target,
                CustomMenusMessageKey.MENU_COMMAND_DENY_MESSAGE,
                CustomMenusMessageKey.MENU_COMMAND_DENY_MESSAGE_PROMPT,
                Material.OAK_SIGN,
                () -> command(target).flatMap(OpenCommandSpec::denyMessage).orElse(""),
                (command, value) -> command.withDenyMessage(value));
    }

    private EditableProperty consoleRow(CommandTarget target) {
        return ToggleProperty.ofBoolean(
                CustomMenusMessageKey.MENU_COMMAND_CONSOLE.key(),
                Material.LEVER,
                () -> command(target).map(OpenCommandSpec::consoleAllowed).orElse(false),
                this::onOff,
                on -> apply(target, command -> command.withConsoleAllowed(on)),
                scheduler);
    }

    private EditableProperty usageRow(CommandTarget target) {
        return optionalTextRow(
                target,
                CustomMenusMessageKey.MENU_COMMAND_USAGE,
                CustomMenusMessageKey.MENU_COMMAND_USAGE_PROMPT,
                Material.WRITABLE_BOOK,
                () -> command(target).flatMap(OpenCommandSpec::usage).orElse(""),
                (command, value) -> command.withUsage(value));
    }

    private EditableProperty optionalTextRow(
            CommandTarget target,
            MessageKey label,
            MessageKey prompt,
            Material icon,
            Supplier<String> current,
            BiFunction<OpenCommandSpec, Optional<String>, OpenCommandSpec> set) {
        return new TextProperty(
                TEXT_INPUT_KEY,
                label.key(),
                prompt.key(),
                icon,
                current,
                raw -> Optional.of(raw),
                value -> setOptional(target, value, set),
                textInput::prompt,
                scheduler);
    }

    private void apply(CommandTarget target, UnaryOperator<OpenCommandSpec> mutation) {
        target.session().setCommand(mutation.apply(seed(target)));
    }

    private void setOptional(
            CommandTarget target, String raw, BiFunction<OpenCommandSpec, Optional<String>, OpenCommandSpec> set) {
        Optional<String> value = isClear(raw) ? Optional.empty() : Optional.of(raw.strip());
        if (value.isEmpty() && command(target).isEmpty()) {
            return;
        }
        target.session().setCommand(set.apply(seed(target), value));
    }

    private static OpenCommandSpec seed(CommandTarget target) {
        return command(target)
                .orElseGet(() -> new OpenCommandSpec(
                        target.menuId().toLowerCase(Locale.ROOT),
                        List.of(),
                        Optional.empty(),
                        Optional.empty(),
                        false));
    }

    private static Optional<OpenCommandSpec> command(CommandTarget target) {
        return target.session().command();
    }

    private static Optional<String> validateName(String raw) {
        String normalised = raw.strip().toLowerCase(Locale.ROOT);
        return COMMAND_WORD.matcher(normalised).matches() ? Optional.of(normalised) : Optional.empty();
    }

    private static boolean isClear(String raw) {
        String value = raw.strip();
        return value.isEmpty()
                || value.equals("-")
                || value.equalsIgnoreCase("none")
                || value.equalsIgnoreCase("clear");
    }

    private String onOff(Player viewer, boolean on) {
        return messages.resolve(
                BukkitRefs.toRef(viewer),
                on ? CustomMenusMessageKey.MENU_PROPERTIES_VALUE_ON : CustomMenusMessageKey.MENU_PROPERTIES_VALUE_OFF,
                Map.of());
    }

    private static EntityEditorLayout codeDefault() {
        return new EntityEditorLayout(
                3,
                PROPERTY_SLOTS,
                BACK_SLOT,
                OptionalInt.empty(),
                Material.FEATHER,
                Material.BARRIER,
                Material.GRAY_STAINED_GLASS_PANE);
    }

    private static ListPropertyLayout defaultAliasLayout() {
        return new ListPropertyLayout(
                6,
                List.of(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34),
                45,
                49,
                Material.PAPER,
                Material.LIME_DYE,
                Material.FEATHER,
                Material.GRAY_STAINED_GLASS_PANE);
    }

    private record CommandTarget(MenuEditSession session, String menuId) {
        private CommandTarget {
            Objects.requireNonNull(session, "session");
            Objects.requireNonNull(menuId, "menuId");
        }
    }
}
