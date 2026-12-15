package com.uxplima.uxmessentials.kits.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.kits.adapter.KitServices;
import com.uxplima.uxmessentials.kits.adapter.inbound.gui.KitManagerMenu;
import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitCommand extends KitCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ContentPermissions.KIT_USE;
    private static final String OTHERS_PERMISSION = ContentPermissions.KIT_OTHERS;
    private static final String PREVIEW_PERMISSION = ContentPermissions.KIT_PREVIEW;
    private static final String EDIT_PERMISSION = ContentPermissions.KIT_EDIT;
    private static final String RESET_PERMISSION = ContentPermissions.KIT_RESET;

    private static final String TARGETS = "targets";
    private static final String NAMED = "player";
    private static final String KIT = "kit";

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final Supplier<ListDisplayMode> listDisplay;
    private final Supplier<ListDisplayMode> previewDisplay;
    private final Scheduler scheduler;

    public KitCommand(
            KitServices services,
            Messages messages,
            Supplier<ListDisplayMode> listDisplay,
            Supplier<ListDisplayMode> previewDisplay,
            Scheduler scheduler) {
        super(services, messages);
        this.listDisplay = Objects.requireNonNull(listDisplay, "listDisplay");
        this.previewDisplay = Objects.requireNonNull(previewDisplay, "previewDisplay");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("kit")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("list").executes(this::runList))
                .then(Commands.literal("show")
                        .requires(Gate.permission(PREVIEW_PERMISSION))
                        .executes(ctx -> usage(ctx, "kit show", "<name>", "Preview a kit"))
                        .then(kitNameArgument("name").executes(this::show)))
                .then(Commands.literal("create")
                        .requires(Gate.permission(EDIT_PERMISSION))
                        .executes(ctx -> usage(ctx, "kit create", "<name>", "Create a kit from inventory"))
                        .then(Commands.argument("name", Args.token()).executes(this::create)))
                .then(Commands.literal("del")
                        .requires(Gate.permission(EDIT_PERMISSION))
                        .executes(ctx -> usage(ctx, "kit del", "<name>", "Delete a kit"))
                        .then(kitNameArgument("name").executes(this::delete)))
                .then(Commands.literal("editor")
                        .requires(Gate.permission(EDIT_PERMISSION))
                        .executes(this::openManager)
                        .then(kitNameArgument("name")
                                .executes(this::openEditor)
                                .then(Commands.literal("save").executes(this::saveEditor))))
                .then(Commands.literal("reset")
                        .requires(Gate.permission(RESET_PERMISSION))
                        .executes(ctx -> usage(ctx, "kit reset", "<player> [kit]", "Reset player kit cooldown"))
                        .then(Commands.argument(TARGETS, ArgumentTypes.players())
                                .suggests(CommandSuggestions.onlinePlayers())
                                .executes(ctx -> resetSelected(ctx, Optional.empty()))
                                .then(kitNameArgument(KIT).executes(ctx -> resetSelected(ctx, kitOf(ctx)))))
                        .then(CommandSuggestions.playerArgument(NAMED)
                                .executes(ctx -> resetNamed(ctx, Optional.empty()))
                                .then(kitNameArgument(KIT).executes(ctx -> resetNamed(ctx, kitOf(ctx))))))
                .then(kitNameArgument("name")
                        .executes(this::claimSelf)
                        .then(playerSelectorArgument("player")
                                .requires(Gate.permission(OTHERS_PERMISSION))
                                .executes(this::give)))
                .build();
    }

    @Override
    public String description() {
        return "Claim a kit; list, preview, create, remove, edit or reset kits.";
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return Optional.of(this::runList);
    }

    private int claimSelf(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        var unused = services.claimKit().claim(ref(sender), KitId.of(ctx.getArgument("name", String.class)));
        return Command.SINGLE_SUCCESS;
    }

    private int give(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        Optional<PlayerRef> target = resolveSelectorTarget(ctx, Sender.audience(ctx.getSource()));
        if (target.isEmpty()) {
            return 0;
        }
        PlayerRef actor = actorRef(sender);
        PlayerRef recipient = target.get();
        KitId kit = KitId.of(ctx.getArgument("name", String.class));
        scheduler.onEntity(recipient, () -> {
            var unused = services.claimKit().claimFor(actor, recipient, kit);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int runList(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player viewer)) {
            return runChatList(ctx);
        }
        if (listDisplay.get() == ListDisplayMode.CHAT) {
            return runChatList(ctx);
        }
        PlayerRef viewerRef = ref(viewer);
        List<KitDefinition> kits = services.listKits().available(viewerRef);
        services.kitMenu().open(viewer, viewerRef, kits);
        return Command.SINGLE_SUCCESS;
    }

    private int runChatList(CommandContext<CommandSourceStack> ctx) {
        services.listKits().list(actorRef(Sender.audience(ctx.getSource())));
        return Command.SINGLE_SUCCESS;
    }

    private int show(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        PlayerRef actor = actorRef(sender);
        KitId id = KitId.of(ctx.getArgument("name", String.class));
        services.showKit().show(actor, id).asValue().ifPresent(definition -> present(sender, actor, definition));
        return Command.SINGLE_SUCCESS;
    }

    private void present(CommandSender sender, PlayerRef actor, KitDefinition definition) {
        if (previewDisplay.get() == ListDisplayMode.GUI && sender instanceof Player player) {
            services.kitPreview().open(player, actor, definition);
        } else {
            renderPreview(sender, definition);
        }
    }

    private void renderPreview(CommandSender sender, KitDefinition definition) {
        feedback.send(
                sender,
                KitsMessageKey.KIT_PREVIEW_HEADER,
                Map.of("kit", definition.id().value()));
        List<KitItem> items = definition.items();
        for (int i = 0; i < items.size(); i++) {
            KitItem item = items.get(i);
            feedback.send(
                    sender,
                    KitsMessageKey.KIT_PREVIEW_ENTRY,
                    Map.of(
                            "slot", Integer.toString(i + 1),
                            "amount", Integer.toString(item.amount()),
                            "item", itemName(item)));
        }
    }

    private int create(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String name = ctx.getArgument("name", String.class);
        if (!KitId.creatable(name)) {
            feedback.send(sender, KitsMessageKey.KIT_EDITOR_ERROR_INVALID_NAME);
            return 0;
        }
        KitId id = KitId.of(name);
        KitDefinition definition = KitDefinition.repeatable(id, inventoryItems(sender), Duration.ZERO);
        services.createKit().create(ref(sender), definition);
        return Command.SINGLE_SUCCESS;
    }

    private int delete(CommandContext<CommandSourceStack> ctx) {
        services.delKit()
                .delete(actorRef(Sender.audience(ctx.getSource())), KitId.of(ctx.getArgument("name", String.class)));
        return Command.SINGLE_SUCCESS;
    }

    private int openManager(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        KitManagerMenu manager = services.kitManager();
        if (manager != null) {
            manager.open(sender, ref(sender));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int openEditor(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        KitId id = KitId.of(ctx.getArgument("name", String.class));
        services.kitEditor()
                .open(ref(sender), id)
                .asValue()
                .ifPresent(kit -> services.kitEditorView().open(sender, ref(sender), kit));
        return Command.SINGLE_SUCCESS;
    }

    private int saveEditor(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        KitId id = KitId.of(ctx.getArgument("name", String.class));
        Optional<KitDefinition> existing =
                services.kitEditor().open(ref(sender), id).asValue();
        existing.ifPresent(kit -> services.kitEditor()
                .redefine(
                        ref(sender),
                        KitDefinition.builder()
                                .id(kit.id())
                                .items(inventoryItems(sender))
                                .cooldown(kit.cooldown())
                                .oneTime(kit.oneTime())
                                .permission(kit.permission())
                                .cost(kit.cost())
                                .build()));
        return Command.SINGLE_SUCCESS;
    }

    private int resetSelected(CommandContext<CommandSourceStack> ctx, Optional<KitId> kit) {
        String typed = raw(ctx, TARGETS);
        if (!typed.startsWith("@")) {
            return resetByName(ctx, typed, kit);
        }
        CommandSender sender = Sender.audience(ctx.getSource());
        List<Player> selected;
        try {
            selected = ctx.getArgument(TARGETS, PlayerSelectorArgumentResolver.class)
                    .resolve(ctx.getSource());
        } catch (CommandSyntaxException unmatched) {
            selected = List.of();
        }
        if (selected.isEmpty()) {
            unknownPlayer(sender, typed);
            return 0;
        }
        PlayerRef actor = actorRef(sender);
        for (Player player : selected) {
            reset(actor, ref(player), kit);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int resetNamed(CommandContext<CommandSourceStack> ctx, Optional<KitId> kit) {
        return resetByName(ctx, ctx.getArgument(NAMED, String.class), kit);
    }

    private int resetByName(CommandContext<CommandSourceStack> ctx, String name, Optional<KitId> kit) {
        CommandSender sender = Sender.audience(ctx.getSource());
        PlayerRef actor = actorRef(sender);
        scheduler.async(() -> {
            NameMatch match;
            try {
                match = services.players().matchByName(name);
            } catch (RuntimeException failure) {
                reply(sender, new MessageLine(SharedMessageKey.COMMAND_ERROR, Map.of()));
                return;
            }
            Optional<PlayerRef> target = match.player();
            if (target.isEmpty()) {
                reply(sender, match.miss(UNKNOWN_PLAYER, Map.of("player", name)));
                return;
            }
            reset(actor, target.get(), kit);
        });
        return Command.SINGLE_SUCCESS;
    }

    private void reset(PlayerRef actor, PlayerRef target, Optional<KitId> kit) {
        Runnable run = () -> {
            if (kit.isPresent()) {
                services.kitReset().reset(actor, target, kit.get());
            } else {
                services.kitReset().resetAll(actor, target);
            }
        };
        scheduler.onEntity(target, run, () -> scheduler.async(run));
    }

    private static Optional<KitId> kitOf(CommandContext<CommandSourceStack> ctx) {
        return Optional.of(KitId.of(ctx.getArgument(KIT, String.class)));
    }

    private static String raw(CommandContext<CommandSourceStack> ctx, String name) {
        for (ParsedCommandNode<CommandSourceStack> node : ctx.getNodes()) {
            if (node.getNode().getName().equals(name)) {
                return node.getRange().get(ctx.getInput());
            }
        }
        throw new IllegalStateException("no argument " + name + " in " + ctx.getInput());
    }

    private void reply(CommandSender sender, MessageLine line) {
        Runnable send = () -> feedback.send(sender, line);
        if (sender instanceof Player player) {
            scheduler.onEntity(ref(player), send);
        } else {
            scheduler.onGlobal(send);
        }
    }

    private static PlayerRef actorRef(CommandSender sender) {
        return sender instanceof Player player ? ref(player) : PlayerRef.system(sender.getName());
    }

    private static String itemName(KitItem item) {
        ItemStack stack = KitItemCodec.decode(item);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            Component name = meta.displayName();
            if (name != null) {
                return PLAIN.serialize(name);
            }
        }
        return prettyMaterial(stack);
    }

    private static String prettyMaterial(ItemStack stack) {
        String key = stack.getType().getKey().getKey().toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(key.length());
        boolean wordStart = true;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '_') {
                out.append(' ');
                wordStart = true;
            } else {
                out.append(wordStart ? Character.toUpperCase(c) : c);
                wordStart = false;
            }
        }
        return out.toString();
    }
}
