package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffRollbackCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_STAFFROLLBACK;
    private static final int DEFAULT_LIMIT = 100;

    private final Scheduler scheduler;

    public StaffRollbackCommand(ModerationServices services, Messages messages, MessageSink sink, Scheduler scheduler) {
        super(services, messages, sink);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("staffrollback")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("staff")
                        .executes(ctx -> run(ctx, DEFAULT_LIMIT))
                        .then(Commands.argument("limit", IntegerArgumentType.integer(1))
                                .executes(ctx -> run(ctx, IntegerArgumentType.getInteger(ctx, "limit")))))
                .build();
    }

    @Override
    public String description() {
        return "Revoke a staff member's still-active sanctions.";
    }

    private int run(CommandContext<CommandSourceStack> ctx, int requested) {
        PlayerRef actor = actor(ctx);
        Optional<PlayerRef> staff = targetByName(ctx, ctx.getArgument("staff", String.class));
        staff.ifPresent(member -> scheduler.async(() -> services.staffRollback().rollback(actor, member, requested)));
        return Command.SINGLE_SUCCESS;
    }
}
