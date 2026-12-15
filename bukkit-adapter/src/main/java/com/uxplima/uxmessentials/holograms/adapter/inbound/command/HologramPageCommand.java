package com.uxplima.uxmessentials.holograms.adapter.inbound.command;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.google.common.base.Splitter;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.holograms.adapter.HologramServices;
import com.uxplima.uxmessentials.holograms.domain.HologramLine;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramPageCommand extends HologramCommandSupport {

    private static final Splitter LINE_SPLITTER = Splitter.on("\\n");

    HologramPageCommand(
            HologramServices services, Messages messages, Supplier<? extends Collection<String>> hologramNames) {
        super(services, messages, hologramNames);
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> nodes() {
        return List.of(Commands.literal("page")
                .then(nameArgument("name")
                        .then(Commands.literal("add")
                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                        .executes(this::add)))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                        .executes(this::remove)))
                        .then(Commands.literal("list").executes(this::list))));
    }

    private int add(CommandContext<CommandSourceStack> ctx) {
        org.bukkit.command.CommandSender sender = Sender.audience(ctx.getSource());
        List<HologramLine> lines = LINE_SPLITTER.splitToList(ctx.getArgument("text", String.class)).stream()
                .map(String::strip)
                .filter(segment -> !segment.isBlank())
                .map(HologramLine::new)
                .toList();
        if (lines.isEmpty()) {
            feedback.send(sender, HologramsMessageKey.HOLOGRAM_MIN_ONE_LINE, Map.of());
            return 0;
        }
        services.addPage().add(actor(ctx), nameArg(ctx), lines);
        return Command.SINGLE_SUCCESS;
    }

    private int remove(CommandContext<CommandSourceStack> ctx) {
        services.removePage().remove(actor(ctx), nameArg(ctx), ctx.getArgument("index", Integer.class) - 1);
        return Command.SINGLE_SUCCESS;
    }

    private int list(CommandContext<CommandSourceStack> ctx) {
        services.listPages().list(actor(ctx), nameArg(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private static HologramName nameArg(CommandContext<CommandSourceStack> ctx) {
        return HologramName.of(ctx.getArgument("name", String.class));
    }
}
