package com.uxplima.uxmessentials.custommenus.adapter.inbound.command;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.custommenus.adapter.CustomMenuLoader;
import com.uxplima.uxmessentials.custommenus.adapter.convert.DeluxeMenusConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.GuiPlusConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.OguiConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.convert.ZMenuConvertService;
import com.uxplima.uxmessentials.custommenus.adapter.inbound.listener.MenuOpenedListener;
import com.uxplima.uxmessentials.custommenus.adapter.spec.MenuSpecPersistence;
import com.uxplima.uxmessentials.custommenus.domain.CustomMenusMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.menu.binding.MenuExecutor;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.Ref;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class MenuCommand implements CommandRegistration {

    private static final String USE = ContentPermissions.MENU_USE;
    private static final String ADMIN = ContentPermissions.MENU_ADMIN;
    private static final String EDITOR = ContentPermissions.MENU_EDITOR;
    private static final String OPEN_OTHERS = ContentPermissions.MENU_OPEN_OTHERS;

    private final Menus menus;
    private final Supplier<List<String>> menuNames;
    private final Supplier<CustomMenuLoader.LoadResult> reload;
    private final Function<String, CustomMenuLoader.SingleLoad> reloadOne;
    private final DeluxeMenusConvertService deluxeMenusConvert;
    private final ZMenuConvertService zMenuConvert;
    private final OguiConvertService oguiConvert;
    private final GuiPlusConvertService guiPlusConvert;
    private final MenuSpecPersistence persistence;
    private final Function<String, Optional<OpenCommandSpec>> openCommandFor;
    private final Consumer<Player> openEditor;
    private final ObjIntConsumer<Player> captureItem;
    private final Path menusDir;
    private final Scheduler scheduler;
    private final CommandFeedback feedback;
    private final MenuOpenedListener opened;

    public MenuCommand(
            Menus menus,
            Supplier<List<String>> menuNames,
            Supplier<CustomMenuLoader.LoadResult> reload,
            Function<String, CustomMenuLoader.SingleLoad> reloadOne,
            DeluxeMenusConvertService deluxeMenusConvert,
            ZMenuConvertService zMenuConvert,
            OguiConvertService oguiConvert,
            GuiPlusConvertService guiPlusConvert,
            MenuSpecPersistence persistence,
            Function<String, Optional<OpenCommandSpec>> openCommandFor,
            Consumer<Player> openEditor,
            ObjIntConsumer<Player> captureItem,
            Path menusDir,
            Scheduler scheduler,
            Messages messages,
            MenuOpenedListener opened) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.menuNames = Objects.requireNonNull(menuNames, "menuNames");
        this.reload = Objects.requireNonNull(reload, "reload");
        this.reloadOne = Objects.requireNonNull(reloadOne, "reloadOne");
        this.deluxeMenusConvert = Objects.requireNonNull(deluxeMenusConvert, "deluxeMenusConvert");
        this.zMenuConvert = Objects.requireNonNull(zMenuConvert, "zMenuConvert");
        this.oguiConvert = Objects.requireNonNull(oguiConvert, "oguiConvert");
        this.guiPlusConvert = Objects.requireNonNull(guiPlusConvert, "guiPlusConvert");
        this.persistence = Objects.requireNonNull(persistence, "persistence");
        this.openCommandFor = Objects.requireNonNull(openCommandFor, "openCommandFor");
        this.openEditor = Objects.requireNonNull(openEditor, "openEditor");
        this.captureItem = Objects.requireNonNull(captureItem, "captureItem");
        this.menusDir = Objects.requireNonNull(menusDir, "menusDir");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
        this.opened = Objects.requireNonNull(opened, "opened");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("menu")
                .requires(Gate.permission(USE))
                .then(Commands.literal("open")
                        .then(nameArgument()
                                .executes(this::open)
                                .then(targetArgument()
                                        .requires(Gate.permission(OPEN_OTHERS))
                                        .executes(this::openForOther))))
                .then(Commands.literal("list").executes(this::list))
                .then(Commands.literal("last").executes(this::last))
                .then(Commands.literal("reload")
                        .requires(Gate.permission(ADMIN))
                        .executes(this::reload)
                        .then(menuArgument().executes(this::reloadOne)))
                .then(Commands.literal("execute")
                        .requires(Gate.permission(ADMIN))
                        .then(Commands.argument("player", PlayerArgument.player())
                                .then(Commands.argument("action", StringArgumentType.greedyString())
                                        .executes(this::executeAction))))
                .then(Commands.literal("dump")
                        .requires(Gate.permission(ADMIN))
                        .then(menuArgument().executes(this::dump)))
                .then(Commands.literal("meta")
                        .requires(Gate.permission(ADMIN))
                        .then(menuArgument().executes(this::meta)))
                .then(Commands.literal("save")
                        .requires(Gate.permission(ADMIN))
                        .then(menuArgument().executes(this::save)))
                .then(Commands.literal("editor")
                        .requires(Gate.permission(EDITOR))
                        .executes(this::editor))
                .then(Commands.literal("captureitem")
                        .requires(Gate.permission(EDITOR))
                        .then(Commands.argument("slot", IntegerArgumentType.integer(0))
                                .executes(this::captureItem)))
                .then(Commands.literal("convert")
                        .requires(Gate.permission(ADMIN))
                        .then(Commands.literal("deluxemenus")
                                .then(Commands.argument("path", StringArgumentType.greedyString())
                                        .executes(this::convertDeluxeMenus)))
                        .then(Commands.literal("zmenu")
                                .then(Commands.argument("path", StringArgumentType.greedyString())
                                        .executes(this::convertZMenu)))
                        .then(Commands.literal("ogui")
                                .then(Commands.argument("path", StringArgumentType.greedyString())
                                        .executes(this::convertOgui)))
                        .then(Commands.literal("guiplus")
                                .then(Commands.argument("path", StringArgumentType.greedyString())
                                        .executes(this::convertGuiPlus))))
                .build();
    }

    @Override
    public String description() {
        return "Open, list, reload, execute, dump, save, edit, capture into, and convert operator custom menus.";
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> nameArgument() {
        return Commands.argument("name", Args.token()).suggests(nameSuggestions());
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> menuArgument() {
        return Commands.argument("menu", Args.token()).suggests(nameSuggestions());
    }

    private SuggestionProvider<CommandSourceStack> nameSuggestions() {
        return (ctx, builder) -> {
            String prefix = builder.getRemainingLowerCase();
            for (String name : menuNames.get()) {
                if (name.toLowerCase(java.util.Locale.ROOT).startsWith(prefix)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "name");
        if (!menuNames.get().contains(name)) {
            feedback.send(player, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        menus.open(player, name, null);
        return Command.SINGLE_SUCCESS;
    }

    private RequiredArgumentBuilder<CommandSourceStack, PlayerSelectorArgumentResolver> targetArgument() {
        return Commands.argument("target", PlayerArgument.player());
    }

    private int openForOther(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = StringArgumentType.getString(ctx, "name");
        if (!menuNames.get().contains(name)) {
            feedback.send(sender, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        Player target = resolveTarget(ctx);
        if (target == null) {
            feedback.send(sender, PlayerArgument.miss(ctx, "target", SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
            return 0;
        }
        PlayerRef executor = sender instanceof Player p ? BukkitRefs.toRef(p) : BukkitRefs.toRef(target);
        String targetName = target.getName();
        Map<String, Object> passthrough = new HashMap<>(MenuExecutor.attach(executor));
        passthrough.putAll(opened.expect(
                target,
                name,
                () -> feedback.send(sender, CustomMenusMessageKey.MENU_OPENED_FOR, Map.of("player", targetName))));
        menus.open(target, name, null, 0, Map.of(), passthrough);
        return Command.SINGLE_SUCCESS;
    }

    private static @Nullable Player resolveTarget(CommandContext<CommandSourceStack> ctx) {
        try {
            PlayerSelectorArgumentResolver resolver = ctx.getArgument("target", PlayerSelectorArgumentResolver.class);
            List<Player> resolved = resolver.resolve(ctx.getSource());
            return resolved.size() == 1 ? resolved.get(0) : null;
        } catch (CommandSyntaxException unmatched) {
            return null;
        }
    }

    private static @Nullable Player resolvePlayer(CommandContext<CommandSourceStack> ctx) {
        try {
            PlayerSelectorArgumentResolver resolver = ctx.getArgument("player", PlayerSelectorArgumentResolver.class);
            List<Player> resolved = resolver.resolve(ctx.getSource());
            return resolved.size() == 1 ? resolved.get(0) : null;
        } catch (CommandSyntaxException unmatched) {
            return null;
        }
    }

    private int list(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        List<String> names = menuNames.get();
        if (names.isEmpty()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_LIST_EMPTY);
            return Command.SINGLE_SUCCESS;
        }
        feedback.send(sender, CustomMenusMessageKey.MENU_LIST_HEADER, Map.of("count", String.valueOf(names.size())));
        for (String name : names) {
            feedback.send(sender, CustomMenusMessageKey.MENU_LIST_ENTRY, Map.of("name", name));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int last(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        if (!menus.reopenLast(player)) {
            feedback.send(player, CustomMenusMessageKey.MENU_NO_LAST);
            return 0;
        }
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandContext<CommandSourceStack> ctx) {
        CustomMenuLoader.LoadResult result = reload.get();
        feedback.send(
                Sender.audience(ctx.getSource()),
                CustomMenusMessageKey.MENU_RELOADED,
                Map.of(
                        "loaded",
                        String.valueOf(result.loaded()),
                        "skipped",
                        String.valueOf(result.skipped().size())));
        return Command.SINGLE_SUCCESS;
    }

    private int reloadOne(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = StringArgumentType.getString(ctx, "menu");
        CustomMenuLoader.SingleLoad result = reloadOne.apply(name);
        if (!result.found()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        feedback.send(
                sender,
                CustomMenusMessageKey.MENU_RELOADED_ONE,
                Map.of(
                        "name", name,
                        "loaded", String.valueOf(result.loaded()),
                        "skipped", String.valueOf(result.skipped())));
        return Command.SINGLE_SUCCESS;
    }

    private int executeAction(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Player target = resolvePlayer(ctx);
        if (target == null) {
            feedback.send(sender, PlayerArgument.miss(ctx, "player", SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
            return 0;
        }
        String actionString = StringArgumentType.getString(ctx, "action").strip();
        if (actionString.isEmpty()) {
            feedback.send(sender, SharedMessageKey.COMMAND_UNKNOWN_PLAYER);
            return 0;
        }
        menus.execute(target, Ref.parse(actionString));
        feedback.send(
                sender, CustomMenusMessageKey.MENU_EXECUTED, Map.of("name", target.getName(), "action", actionString));
        return Command.SINGLE_SUCCESS;
    }

    private int dump(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = StringArgumentType.getString(ctx, "menu");
        Optional<MenuSpec> found = menus.registeredSpec(name);
        if (found.isEmpty()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        MenuSpec spec = found.get();
        feedback.send(
                sender,
                CustomMenusMessageKey.MENU_DUMP_HEADER,
                Map.of(
                        "name", name,
                        "title", plainTitle(spec.title()),
                        "rows", String.valueOf(spec.rows()),
                        "items", String.valueOf(spec.items().size())));
        spec.items()
                .forEach((id, item) ->
                        feedback.send(sender, CustomMenusMessageKey.MENU_DUMP_ITEM, dumpItemPlaceholders(id, item)));
        return Command.SINGLE_SUCCESS;
    }

    private int meta(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = StringArgumentType.getString(ctx, "menu");
        Optional<MenuSpec> found = menus.registeredSpec(name);
        if (found.isEmpty()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        feedback.send(sender, CustomMenusMessageKey.MENU_META, metaPlaceholders(name, found.get()));
        return Command.SINGLE_SUCCESS;
    }

    private int save(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = StringArgumentType.getString(ctx, "menu");
        Optional<MenuSpec> found = menus.registeredSpec(name);
        if (found.isEmpty()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_NOT_FOUND, Map.of("name", name));
            return 0;
        }
        MenuSpec spec = found.get();
        OpenCommandSpec command = openCommandFor.apply(name).orElse(null);
        scheduler.async(() -> {
            MenuSpecPersistence.SaveResult result = persistence.save(menusDir, name, spec, command);
            scheduler.onGlobal(() -> reportSave(sender, name, result));
        });
        return Command.SINGLE_SUCCESS;
    }

    private void reportSave(CommandSender sender, String name, MenuSpecPersistence.SaveResult result) {
        switch (result.status()) {
            case SAVED -> {
                var unused = reloadOne.apply(name);
                feedback.send(sender, CustomMenusMessageKey.MENU_SAVED, Map.of("name", name));
            }
            case INVALID_REFS ->
                feedback.send(
                        sender,
                        CustomMenusMessageKey.MENU_SAVE_INVALID,
                        Map.of("name", name, "missing", String.join(", ", result.missingRefs())));
            case IO_ERROR -> feedback.send(sender, CustomMenusMessageKey.MENU_SAVE_FAILED, Map.of("name", name));
        }
    }

    private int editor(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        openEditor.accept(player);
        return Command.SINGLE_SUCCESS;
    }

    private int captureItem(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        captureItem.accept(player, IntegerArgumentType.getInteger(ctx, "slot"));
        return Command.SINGLE_SUCCESS;
    }

    private static Map<String, String> dumpItemPlaceholders(String id, MenuItemSpec item) {
        return Map.of(
                "id", id,
                "slots", slotsText(item),
                "material", item.material(),
                "actions", String.valueOf(actionCount(item)));
    }

    private static Map<String, String> metaPlaceholders(String name, MenuSpec spec) {
        return Map.of(
                "name", name,
                "title", plainTitle(spec.title()),
                "rows", String.valueOf(spec.rows()),
                "items", String.valueOf(spec.items().size()),
                "has-list", String.valueOf(hasList(spec)),
                "has-bedrock", String.valueOf(spec.bedrock().isPresent()),
                "chest-only", String.valueOf(spec.chestOnly()),
                "bottom-inventory", String.valueOf(spec.bottomInventory()));
    }

    private static String slotsText(MenuItemSpec item) {
        return item.slots().slots().stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static int actionCount(MenuItemSpec item) {
        return item.click().actions().values().stream().mapToInt(List::size).sum();
    }

    private static boolean hasList(MenuSpec spec) {
        return spec.items().values().stream().anyMatch(item -> item.list().isPresent());
    }

    private static String plainTitle(String title) {
        return MiniMessage.miniMessage().stripTags(title);
    }

    private int convertDeluxeMenus(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String path = StringArgumentType.getString(ctx, "path");
        var report = deluxeMenusConvert.convert(path);
        if (!report.found()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_CONVERT_FAILED, Map.of("path", path));
            return 0;
        }
        reportConverted(sender, report.converted(), report.skipped(), report.warnings());
        return Command.SINGLE_SUCCESS;
    }

    private int convertZMenu(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String path = StringArgumentType.getString(ctx, "path");
        var report = zMenuConvert.convert(path);
        if (!report.found()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_CONVERT_FAILED, Map.of("path", path));
            return 0;
        }
        reportConverted(sender, report.converted(), report.skipped(), report.warnings());
        return Command.SINGLE_SUCCESS;
    }

    private int convertOgui(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String path = StringArgumentType.getString(ctx, "path");
        var report = oguiConvert.convert(path);
        if (!report.found()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_CONVERT_FAILED, Map.of("path", path));
            return 0;
        }
        reportConverted(sender, report.converted(), report.skipped(), report.warnings());
        return Command.SINGLE_SUCCESS;
    }

    private int convertGuiPlus(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String path = StringArgumentType.getString(ctx, "path");
        var report = guiPlusConvert.convert(path);
        if (!report.found()) {
            feedback.send(sender, CustomMenusMessageKey.MENU_CONVERT_FAILED, Map.of("path", path));
            return 0;
        }
        reportConverted(sender, report.converted(), report.skipped(), report.warnings());
        return Command.SINGLE_SUCCESS;
    }

    private void reportConverted(CommandSender sender, int converted, int skipped, int warnings) {
        feedback.send(
                sender,
                CustomMenusMessageKey.MENU_CONVERTED,
                Map.of(
                        "converted", String.valueOf(converted),
                        "skipped", String.valueOf(skipped),
                        "warnings", String.valueOf(warnings)));
    }
}
