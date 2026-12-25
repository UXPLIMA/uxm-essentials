package com.uxplima.uxmessentials.custommenus.adapter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.custommenus.adapter.convert.DeluxeMenusConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.DeluxeMenusConverter;
import com.uxplima.uxmessentials.custommenus.adapter.convert.GuiPlusConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.GuiPlusConverter;
import com.uxplima.uxmessentials.custommenus.adapter.convert.OguiConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.OguiConverter;
import com.uxplima.uxmessentials.custommenus.adapter.convert.ZMenuConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.ZMenuConverter;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.MenuCommand;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.MenuOpenCommand;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.command.OpenCommandSpec;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuClickActionsView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuCommandEditorView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuEditorView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuGridView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuItemEditorView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuPropertiesView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuRefListEditor;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.gui.MenuRequirementsView;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuEditLockListener;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuOpenedListener;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuOpenerInteractListener;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuOpenerJoinListener;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuSwapListener;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.OpenerItems;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.OpenerSpec;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuFileWriter;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuSpecPersistence;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiEntry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.FormReportingScreen;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.module.ModuleId;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.reload.ReloadResult;
import com.uxplima.uxmessentials.shared.application.reload.ReloadTask;
import com.uxplima.uxmessentials.shared.domain.message.ReloadMessageKey;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.spec.MenuSpecLoader;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CustomMenusWiring {

    private CustomMenusWiring() {}

    public static Wired wire(
            Plugin plugin,
            Menus menus,
            MenuBindings bindings,
            Path dataFolder,
            Logger log,
            Scheduler scheduler,
            Messages messages,
            GuiText guiText,
            Supplier<Theme> theme,
            GuiLayouts guiLayouts,
            TextInput textInput,
            ManagementGuiRegistry guiRegistry,
            FormReportingScreen forms) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(guiRegistry, "guiRegistry");
        Objects.requireNonNull(forms, "forms");

        CustomPlaceholders customPlaceholders = new CustomPlaceholders(bindings);
        CustomMenuLoader loader = new CustomMenuLoader(new MenuSpecLoader(), bindings, menus, log, customPlaceholders);
        OpenerLoader openerLoader = new OpenerLoader(log);
        Path menusDir = dataFolder.resolve("menus");
        Path openersFile = menusDir.resolve("openers.conf");

        CustomMenuLoader.LoadResult first = loader.loadFrom(menusDir);
        OpenerLoader.OpenerConfig firstOpeners = openerLoader.loadConfig(openersFile, Set.copyOf(first.loadedNames()));
        AtomicReference<List<String>> names = new AtomicReference<>(first.loadedNames());
        AtomicReference<Map<String, OpenCommandSpec>> openCommands = new AtomicReference<>(first.openCommands());
        AtomicReference<List<OpenerSpec>> openers = new AtomicReference<>(firstOpeners.openers());
        AtomicReference<Optional<String>> swapMenu = new AtomicReference<>(firstOpeners.swapMenu());

        Supplier<List<String>> nameSupplier = names::get;
        Supplier<List<OpenerSpec>> openerSupplier = openers::get;
        Supplier<Optional<String>> swapMenuSupplier = swapMenu::get;
        Supplier<CustomMenuLoader.LoadResult> reload = () -> {
            CustomMenuLoader.LoadResult result = loader.loadFrom(menusDir);
            OpenerLoader.OpenerConfig reloaded = openerLoader.loadConfig(openersFile, Set.copyOf(result.loadedNames()));
            names.set(result.loadedNames());
            openCommands.set(result.openCommands());
            openers.set(reloaded.openers());
            swapMenu.set(reloaded.swapMenu());
            return result;
        };
        Function<String, CustomMenuLoader.SingleLoad> reloadOne = name -> {
            CustomMenuLoader.SingleLoad result = loader.loadSingle(menusDir, name);
            if (result.found() && result.loaded() > 0) {
                names.updateAndGet(current -> withName(current, name));
            }
            return result;
        };
        DeluxeMenusConvertService deluxeMenusConvert =
                new DeluxeMenusConvertService(menusDir, new DeluxeMenusConverter(), log);
        ZMenuConvertService zMenuConvert = new ZMenuConvertService(menusDir, new ZMenuConverter(), log);
        OguiConvertService oguiConvert = new OguiConvertService(menusDir, new OguiConverter(), log);
        GuiPlusConvertService guiPlusConvert = new GuiPlusConvertService(menusDir, new GuiPlusConverter(), log);
        MenuSpecPersistence persistence = new MenuSpecPersistence(new MenuFileWriter(), bindings, log);
        Function<String, Optional<OpenCommandSpec>> openCommandFor = name -> {
            Map<String, OpenCommandSpec> current = openCommands.get();
            return current == null ? Optional.empty() : Optional.ofNullable(current.get(name));
        };
        java.util.function.Consumer<String> forget = name -> {
            menus.unregisterSpec(name);
            names.updateAndGet(current -> withoutName(current, name));
            openCommands.updateAndGet(current -> withoutCommand(current, name));
        };
        MenuEditorService editorService = new MenuEditorService(
                menusDir, persistence, menus::registeredSpec, openCommandFor, reloadOne, forget, log);
        MenuEditLocks editLocks = new MenuEditLocks();
        AtomicReference<MenuEditorView> editorViewRef = new AtomicReference<>();
        AtomicReference<MenuGridView> gridViewRef = new AtomicReference<>();
        AtomicReference<MenuPropertiesView> propertiesViewRef = new AtomicReference<>();
        AtomicReference<MenuItemEditorView> itemEditorViewRef = new AtomicReference<>();
        MenuRefListEditor refListEditor =
                new MenuRefListEditor(guiText, scheduler, textInput, "menu.action-editor.arg");
        MenuClickActionsView clickActionsView = new MenuClickActionsView(guiText, refListEditor, bindings::schema);
        MenuRequirementsView requirementsView = new MenuRequirementsView(
                menus,
                guiText,
                new PaperScheduler(plugin),
                guiLayouts,
                refListEditor,
                bindings::schema,
                (player, viewer) -> Objects.requireNonNull(itemEditorViewRef.get(), "itemEditorView")
                        .reopen(player, viewer));
        MenuItemEditorView itemEditorView = new MenuItemEditorView(
                menus,
                guiText,
                theme,
                new PaperScheduler(plugin),
                messages,
                textInput,
                guiLayouts,
                (player, viewer) ->
                        Objects.requireNonNull(gridViewRef.get(), "gridView").reopenGrid(viewer),
                clickActionsView,
                requirementsView);
        itemEditorViewRef.set(itemEditorView);
        MenuCommandEditorView commandEditorView = new MenuCommandEditorView(
                menus,
                guiText,
                theme,
                new PaperScheduler(plugin),
                messages,
                textInput,
                guiLayouts,
                (player, viewer) -> Objects.requireNonNull(propertiesViewRef.get(), "propertiesView")
                        .reopen(player, viewer));
        java.util.function.BiConsumer<String, Optional<OpenCommandSpec>> rememberCommand =
                (name, command) -> openCommands.updateAndGet(current -> withCommand(current, name, command));
        MenuPropertiesView propertiesView = new MenuPropertiesView(
                menus,
                guiText,
                new PaperScheduler(plugin),
                messages,
                editorService,
                editLocks,
                menus::registeredSpec,
                openCommandFor,
                rememberCommand,
                guiLayouts,
                bindings::schema,
                refListEditor,
                commandEditorView,
                textInput,
                (player, id) -> Objects.requireNonNull(gridViewRef.get(), "gridView")
                        .open(player, BukkitRefs.toRef(player), id),
                (player, id) -> Objects.requireNonNull(editorViewRef.get(), "editorView")
                        .overview()
                        .open(player, id),
                (player, viewer) -> Objects.requireNonNull(editorViewRef.get(), "editorView")
                        .open(player, viewer));
        propertiesViewRef.set(propertiesView);
        MenuGridView gridView = new MenuGridView(
                menus,
                guiText,
                scheduler,
                editorService,
                editLocks,
                menus::registeredSpec,
                (player, id) -> Objects.requireNonNull(editorViewRef.get(), "editorView")
                        .overview()
                        .open(player, id),
                itemEditorView);
        gridViewRef.set(gridView);
        MenuEditorView editorView = new MenuEditorView(
                menus,
                guiText,
                scheduler,
                editorService,
                editLocks,
                nameSupplier,
                menus::registeredSpec,
                guiLayouts,
                textInput,
                (player, id) -> gridView.open(player, BukkitRefs.toRef(player), id),
                (player, id) -> propertiesView.open(player, BukkitRefs.toRef(player), id),
                guiRegistry.trail());
        editorViewRef.set(editorView);
        guiRegistry.register(new ManagementGuiEntry(
                "custommenus",
                CustomMenusMessageKey.MENU_EDITOR_TITLE,
                org.bukkit.Material.ITEM_FRAME,
                ContentPermissions.MENU_EDITOR,
                editorView::open));
        MenuOpenedListener openedListener = new MenuOpenedListener(scheduler);
        forms.listen(openedListener::formSent);
        MenuCommand command = new MenuCommand(
                menus,
                nameSupplier,
                reload,
                reloadOne,
                deluxeMenusConvert,
                zMenuConvert,
                oguiConvert,
                guiPlusConvert,
                persistence,
                openCommandFor,
                player -> editorView.open(player, BukkitRefs.toRef(player)),
                (player, slot) -> gridView.captureHeldItem(player, BukkitRefs.toRef(player), slot),
                menusDir,
                scheduler,
                messages,
                openedListener);

        List<CommandRegistration> commands = new ArrayList<>();
        commands.add(command);
        first.openCommands()
                .forEach((menuId, spec) -> commands.add(new MenuOpenCommand(menus, menuId, spec, messages)));

        OpenerItems openerItems = new OpenerItems(plugin);
        List<Listener> listeners = List.of(
                new MenuOpenerInteractListener(menus, nameSupplier, openerItems),
                new MenuOpenerJoinListener(openerSupplier, openerItems),
                new MenuSwapListener(menus, swapMenuSupplier, nameSupplier),
                new MenuEditLockListener(editLocks),
                openedListener);
        return new Wired(commands, nameSupplier, listeners, reload);
    }

    private static List<String> withName(List<String> current, String name) {
        if (current.contains(name)) {
            return current;
        }
        List<String> next = new ArrayList<>(current);
        next.add(name);
        return List.copyOf(next);
    }

    private static List<String> withoutName(List<String> current, String name) {
        if (!current.contains(name)) {
            return current;
        }
        List<String> next = new ArrayList<>(current);
        next.remove(name);
        return List.copyOf(next);
    }

    private static Map<String, OpenCommandSpec> withCommand(
            Map<String, OpenCommandSpec> current, String name, Optional<OpenCommandSpec> command) {
        Map<String, OpenCommandSpec> next = new java.util.LinkedHashMap<>(current == null ? Map.of() : current);
        command.ifPresentOrElse(spec -> next.put(name, spec), () -> next.remove(name));
        return Map.copyOf(next);
    }

    private static Map<String, OpenCommandSpec> withoutCommand(Map<String, OpenCommandSpec> current, String name) {
        if (!current.containsKey(name)) {
            return current;
        }
        Map<String, OpenCommandSpec> next = new java.util.LinkedHashMap<>(current);
        next.remove(name);
        return Map.copyOf(next);
    }

    public record Wired(
            List<CommandRegistration> commands,
            Supplier<List<String>> menuNames,
            List<Listener> listeners,
            Supplier<CustomMenuLoader.LoadResult> reload) {
        public Wired {
            commands = List.copyOf(commands);
            Objects.requireNonNull(menuNames, "menuNames");
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(reload, "reload");
        }

        public ReloadTask reloadTask(ModuleId module) {
            Objects.requireNonNull(module, "module");
            Supplier<CustomMenuLoader.LoadResult> run = reload;
            return new ReloadTask() {
                @Override
                public String name() {
                    return module.value();
                }

                @Override
                public Optional<ModuleId> module() {
                    return Optional.of(module);
                }

                @Override
                public ReloadResult run() {
                    CustomMenuLoader.LoadResult result = run.get();
                    return ReloadResult.applied(
                            ReloadMessageKey.MENUS,
                            "loaded",
                            result.loaded(),
                            "skipped",
                            result.skipped().size());
                }
            };
        }
    }
}
