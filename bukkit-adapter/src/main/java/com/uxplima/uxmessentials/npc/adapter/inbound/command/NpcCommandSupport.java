package com.uxplima.uxmessentials.npc.adapter.inbound.command;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmessentials.npc.adapter.NpcServices;
import com.uxplima.uxmessentials.npc.domain.NpcMessageKey;
import com.uxplima.uxmessentials.npc.domain.NpcName;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
abstract class NpcCommandSupport {

    static final List<String> BOOLEAN_WORDS = List.of("true", "false");

    final NpcServices services;
    final CommandFeedback feedback;
    private final Supplier<? extends Collection<String>> npcNames;

    NpcCommandSupport(NpcServices services, Supplier<? extends Collection<String>> npcNames, Messages messages) {
        this.services = Objects.requireNonNull(services, "services");
        this.npcNames = Objects.requireNonNull(npcNames, "npcNames");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    final RequiredArgumentBuilder<CommandSourceStack, String> nameArgument() {
        return Commands.argument("name", StringArgumentType.string()).suggests(nameSuggestions());
    }

    final int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        feedback.usage(Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    final PlayerRef actor(CommandContext<CommandSourceStack> ctx) {
        return CommandFeedback.refOf(Sender.audience(ctx.getSource()));
    }

    final SuggestionProvider<CommandSourceStack> nameSuggestions() {
        return CommandSuggestions.fromStrings(npcNames);
    }

    final LiteralArgumentBuilder<CommandSourceStack> name(String literal, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .executes(ctx -> usage(ctx, "npc " + literal, "<name>", "Manage NPC " + literal))
                .then(nameArgument().executes(action));
    }

    final LiteralArgumentBuilder<CommandSourceStack> greedy(String literal, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .executes(ctx -> usage(ctx, "npc " + literal, "<name> <text>", "Set NPC " + literal))
                .then(nameArgument()
                        .executes(ctx -> usage(ctx, "npc " + literal, "<name> <text>", "Set NPC " + literal))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .executes(action)));
    }

    final LiteralArgumentBuilder<CommandSourceStack> bool(String literal, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .then(nameArgument()
                        .then(Commands.argument("value", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                .suggests((ctx, builder) -> suggest(builder, BOOLEAN_WORDS))
                                .executes(action)));
    }

    final @Nullable Player player(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (sender instanceof Player player) {
            return player;
        }
        feedback.send(sender, NpcMessageKey.NPC_PLAYERS_ONLY, Map.of());
        return null;
    }

    static NpcName nameArg(CommandContext<CommandSourceStack> ctx) {
        return NpcName.of(ctx.getArgument("name", String.class));
    }

    static String value(CommandContext<CommandSourceStack> ctx) {
        return ctx.getArgument("value", String.class);
    }

    static PlayerRef ref(Player player) {
        return BukkitRefs.toRef(player);
    }

    static Position position(Player player) {
        return BukkitRefs.toPosition(Objects.requireNonNull(player.getLocation(), "player location"));
    }

    static @Nullable EntityType parseRenderableType(String word) {
        EntityType type;
        try {
            type = EntityType.valueOf(word.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
        return isRenderableType(type) ? type : null;
    }

    static boolean isRenderableType(EntityType type) {
        return isLiving(type) || isSupportedDisplayType(type);
    }

    static boolean isLiving(EntityType type) {
        if (type == EntityType.PLAYER) {
            return true;
        }
        Class<?> entityClass = type.getEntityClass();
        return entityClass != null && LivingEntity.class.isAssignableFrom(entityClass);
    }

    static boolean isSupportedDisplayType(EntityType type) {
        return type == EntityType.INTERACTION
                || type == EntityType.BLOCK_DISPLAY
                || type == EntityType.ITEM_DISPLAY
                || type == EntityType.TEXT_DISPLAY;
    }

    static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, List<String> words) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String word : words) {
            if (word.startsWith(prefix)) {
                builder.suggest(word);
            }
        }
        return builder.buildFuture();
    }
}
