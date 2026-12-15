package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LockdownCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_LOCKDOWN;
    private static final String STATE_ARG = "state";
    private static final String ON = "on";
    private static final String OFF = "off";

    private final Scheduler scheduler;

    public LockdownCommand(ModerationServices services, Messages messages, MessageSink sink, Scheduler scheduler) {
        super(services, messages, sink);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("lockdown")
                .requires(Gate.permission(PERMISSION))
                .executes(ctx -> run(ctx, Optional.empty()))
                .then(Commands.argument(STATE_ARG, Args.token())
                        .suggests(CommandSuggestions.fromStrings(() -> List.of(ON, OFF)))
                        .executes(ctx -> run(ctx, Optional.of(ctx.getArgument(STATE_ARG, String.class)))))
                .build();
    }

    @Override
    public String description() {
        return "Lock the server so only bypass holders can join.";
    }

    private int run(CommandContext<CommandSourceStack> ctx, Optional<String> state) {
        PlayerRef actor = actor(ctx);
        scheduler.async(() -> apply(actor, state));
        return Command.SINGLE_SUCCESS;
    }

    private void apply(PlayerRef actor, Optional<String> state) {
        boolean target = state.map(LockdownCommand::parse)
                .orElseGet(() -> !services.lockdown().isLockedDown());
        services.lockdown().setLockdown(actor, target);
    }

    private static boolean parse(String state) {
        return state.equalsIgnoreCase(ON);
    }
}
