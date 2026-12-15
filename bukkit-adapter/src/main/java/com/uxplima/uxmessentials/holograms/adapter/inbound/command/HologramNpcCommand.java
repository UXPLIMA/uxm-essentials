package com.uxplima.uxmessentials.holograms.adapter.inbound.command;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.holograms.adapter.HologramServices;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramNpcCommand extends HologramCommandSupport {

    private final Supplier<? extends Collection<String>> npcNames;

    HologramNpcCommand(
            HologramServices services,
            Messages messages,
            Supplier<? extends Collection<String>> hologramNames,
            Supplier<? extends Collection<String>> npcNames) {
        super(services, messages, hologramNames);
        this.npcNames = Objects.requireNonNull(npcNames, "npcNames");
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> nodes() {
        return List.of(linkNode(), name("unlinknpc", this::unlink));
    }

    private LiteralArgumentBuilder<CommandSourceStack> linkNode() {
        return Commands.literal("linknpc")
                .executes(ctx -> usage(ctx, "hologram linknpc", "<hologram> <npc>", "Link a hologram to an NPC"))
                .then(nameArgument("name")
                        .executes(
                                ctx -> usage(ctx, "hologram linknpc", "<hologram> <npc>", "Link a hologram to an NPC"))
                        .then(Commands.argument("npc", StringArgumentType.string())
                                .suggests(CommandSuggestions.fromStrings(npcNames))
                                .executes(this::link)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> name(String literal, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .executes(ctx -> usage(ctx, "hologram " + literal, "<name>", "Manage hologram " + literal))
                .then(nameArgument("name").executes(action));
    }

    private int link(CommandContext<CommandSourceStack> ctx) {
        String npc = ctx.getArgument("npc", String.class);
        services.linkNpc().link(actor(ctx), nameArg(ctx), npc);
        return Command.SINGLE_SUCCESS;
    }

    private int unlink(CommandContext<CommandSourceStack> ctx) {
        services.unlinkNpc().unlink(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private static HologramName nameArg(CommandContext<CommandSourceStack> ctx) {
        return HologramName.of(ctx.getArgument("name", String.class));
    }
}
