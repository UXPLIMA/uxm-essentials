package com.uxplima.uxmessentials.communication.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MeCommand extends CommunicationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.COMMUNICATION_ME;
    private static final String ACTION_ARG = "action";

    private final Notifier notifier;
    private final Scheduler scheduler;

    public MeCommand(Messages messages, Notifier notifier, Scheduler scheduler) {
        super(messages);
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("me")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument(ACTION_ARG, StringArgumentType.greedyString())
                        .executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Broadcast an action message about yourself.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player actor = player(ctx);
        if (actor == null) {
            return 0;
        }
        Map<String, String> placeholders =
                Map.of("player", actor.getName(), ACTION_ARG, StringArgumentType.getString(ctx, ACTION_ARG));
        scheduler.onGlobal(() -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                notifier.send(ref(viewer), CommunicationMessageKey.ME, placeholders);
            }
        });
        return Command.SINGLE_SUCCESS;
    }
}
