package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.adapter.outbound.EquipmentPayloads;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ClickActionValueCheck;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.action.ClickAction;
import com.uxplima.uxmessentials.shared.domain.action.ClickActionType;
import com.uxplima.uxmessentials.shared.domain.action.ClickTrigger;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class NpcActionCommands extends NpcCommandSupport {

    private static final List<String> TRIGGER_WORDS = List.of("left", "right", "any");
    private static final List<String> TYPE_WORDS = List.of(
            "console",
            "player",
            "player_op",
            "message",
            "actionbar",
            "title",
            "sound",
            "connect",
            "delay",
            "random",
            "chance",
            "permission",
            "condition",
            "cost",
            "give");

    private static final String HAND_KEYWORD = "hand";

    NpcActionCommands(
            NpcServices services,
            java.util.function.Supplier<? extends java.util.Collection<String>> npcNames,
            Messages messages) {
        super(services, npcNames, messages);
    }

    LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("action")
                .then(actionAddNode())
                .then(actionEditNode("add_before", this::actionAddBefore))
                .then(actionEditNode("add_after", this::actionAddAfter))
                .then(actionEditNode("set", this::actionSet))
                .then(actionMoveNode("move_up", this::actionMoveUp))
                .then(actionMoveNode("move_down", this::actionMoveDown))
                .then(Commands.literal("list").then(nameArgument().executes(this::actionList)))
                .then(Commands.literal("remove")
                        .then(nameArgument()
                                .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                        .executes(this::actionRemove))))
                .then(Commands.literal("clear").then(nameArgument().executes(this::actionClear)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> actionAddNode() {
        return Commands.literal("add")
                .then(nameArgument()
                        .then(Commands.argument("trigger", Args.token())
                                .suggests(this::suggestTriggers)
                                .then(Commands.argument("type", Args.token())
                                        .suggests(this::suggestTypes)
                                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                                .executes(this::actionAdd)))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> actionEditNode(
            String literal, Command<CommandSourceStack> exec) {
        return Commands.literal(literal)
                .then(nameArgument()
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .then(Commands.argument("trigger", Args.token())
                                        .suggests(this::suggestTriggers)
                                        .then(Commands.argument("type", Args.token())
                                                .suggests(this::suggestTypes)
                                                .then(Commands.argument("value", StringArgumentType.greedyString())
                                                        .executes(exec))))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> actionMoveNode(
            String literal, Command<CommandSourceStack> exec) {
        return Commands.literal(literal)
                .then(nameArgument()
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .executes(exec)));
    }

    private int actionAdd(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        ClickAction action = parseAction(sender, ctx);
        if (action == null) {
            return 0;
        }
        services.addAction().add(actor(ctx), nameArg(ctx), action);
        return Command.SINGLE_SUCCESS;
    }

    private int actionAddBefore(CommandContext<CommandSourceStack> ctx) {
        return insertAt(ctx, false);
    }

    private int actionAddAfter(CommandContext<CommandSourceStack> ctx) {
        return insertAt(ctx, true);
    }

    private int insertAt(CommandContext<CommandSourceStack> ctx, boolean after) {
        CommandSender sender = Sender.audience(ctx.getSource());
        ClickAction action = parseAction(sender, ctx);
        if (action == null) {
            return 0;
        }
        services.insertAction()
                .insert(actor(ctx), nameArg(ctx), ctx.getArgument("index", Integer.class), after, action);
        return Command.SINGLE_SUCCESS;
    }

    private int actionSet(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        ClickAction action = parseAction(sender, ctx);
        if (action == null) {
            return 0;
        }
        services.setAction().set(actor(ctx), nameArg(ctx), ctx.getArgument("index", Integer.class), action);
        return Command.SINGLE_SUCCESS;
    }

    private int actionMoveUp(CommandContext<CommandSourceStack> ctx) {
        return moveAction(ctx, true);
    }

    private int actionMoveDown(CommandContext<CommandSourceStack> ctx) {
        return moveAction(ctx, false);
    }

    private int moveAction(CommandContext<CommandSourceStack> ctx, boolean up) {
        services.moveAction().move(actor(ctx), nameArg(ctx), ctx.getArgument("index", Integer.class), up);
        return Command.SINGLE_SUCCESS;
    }

    private @Nullable ClickAction parseAction(CommandSender sender, CommandContext<CommandSourceStack> ctx) {
        ClickTrigger trigger = parseTrigger(ctx.getArgument("trigger", String.class));
        if (trigger == null) {
            feedback.send(
                    sender,
                    NpcMessageKey.NPC_INVALID_TRIGGER,
                    Map.of("trigger", ctx.getArgument("trigger", String.class)));
            return null;
        }
        String typeWord = ctx.getArgument("type", String.class);
        ClickActionType type = ClickActionValueCheck.parseType(typeWord).orElse(null);
        if (type == null) {
            feedback.send(sender, NpcMessageKey.NPC_INVALID_ACTION_TYPE, Map.of("type", typeWord));
            return null;
        }
        String value = resolveValue(sender, type, value(ctx));
        if (value == null) {
            return null;
        }
        ClickActionValueCheck.Result check = ClickActionValueCheck.check(type, value);
        if (check instanceof ClickActionValueCheck.Result.Invalid invalid) {
            feedback.send(
                    sender,
                    NpcMessageKey.NPC_INVALID_ACTION_VALUE,
                    Map.of("value", value, "type", typeWord.toLowerCase(Locale.ROOT), "hint", invalid.hint()));
            return null;
        }
        return new ClickAction(trigger, type, value);
    }

    private @Nullable String resolveValue(CommandSender sender, ClickActionType type, String rawValue) {
        if (type != ClickActionType.GIVE || !rawValue.strip().equalsIgnoreCase(HAND_KEYWORD)) {
            return rawValue;
        }
        if (!(sender instanceof Player player)) {
            feedback.send(sender, NpcMessageKey.NPC_PLAYERS_ONLY, Map.of());
            return null;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            feedback.send(sender, NpcMessageKey.NPC_GIVE_EMPTY_HAND, Map.of());
            return null;
        }
        return EquipmentPayloads.serialize(hand);
    }

    private int actionList(CommandContext<CommandSourceStack> ctx) {
        services.listActions().list(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private int actionRemove(CommandContext<CommandSourceStack> ctx) {
        services.removeAction().remove(actor(ctx), nameArg(ctx), ctx.getArgument("index", Integer.class));
        return Command.SINGLE_SUCCESS;
    }

    private int actionClear(CommandContext<CommandSourceStack> ctx) {
        services.clearActions().clear(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Suggestions> suggestTriggers(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return suggest(builder, TRIGGER_WORDS);
    }

    private CompletableFuture<Suggestions> suggestTypes(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        return suggest(builder, TYPE_WORDS);
    }

    private static @Nullable ClickTrigger parseTrigger(String word) {
        return switch (word.strip().toLowerCase(Locale.ROOT)) {
            case "left" -> ClickTrigger.LEFT_CLICK;
            case "right" -> ClickTrigger.RIGHT_CLICK;
            case "any" -> ClickTrigger.ANY;
            default -> null;
        };
    }
}
