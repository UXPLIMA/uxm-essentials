package com.uxplima.uxmessentials.communication.adapter.inbound.command;

import java.util.Objects;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.communication.adapter.outbound.BukkitAnnouncerBroadcaster;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BroadcastCommand implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.COMMUNICATION_BROADCAST;
    private static final String MESSAGE_ARG = "message";

    private final BukkitAnnouncerBroadcaster broadcaster;

    public BroadcastCommand(BukkitAnnouncerBroadcaster broadcaster) {
        this.broadcaster = Objects.requireNonNull(broadcaster, "broadcaster");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("broadcast")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument(MESSAGE_ARG, StringArgumentType.greedyString())
                        .executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Send an announcement to all online players.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        String message = StringArgumentType.getString(ctx, MESSAGE_ARG);
        broadcaster.broadcast(message);
        return Command.SINGLE_SUCCESS;
    }
}
