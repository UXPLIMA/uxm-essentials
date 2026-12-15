package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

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
public final class ModStatsCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_STATS;
    private static final int MAX_DAYS = 3650;

    private final Scheduler scheduler;

    public ModStatsCommand(ModerationServices services, Messages messages, MessageSink sink, Scheduler scheduler) {
        super(services, messages, sink);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("modstats")
                .requires(Gate.permission(PERMISSION))
                .executes(ctx -> serverWide(ctx, OptionalInt.empty()))
                .then(Commands.argument("days", IntegerArgumentType.integer(1))
                        .executes(ctx -> serverWide(ctx, days(ctx))))
                .then(CommandSuggestions.playerArgument("staff")
                        .executes(ctx -> perStaff(ctx, OptionalInt.empty()))
                        .then(Commands.argument("days", IntegerArgumentType.integer(1))
                                .executes(ctx -> perStaff(ctx, days(ctx)))))
                .build();
    }

    @Override
    public String description() {
        return "Show staff punishment analytics.";
    }

    private int serverWide(CommandContext<CommandSourceStack> ctx, OptionalInt days) {
        PlayerRef viewer = actor(ctx);
        scheduler.async(() -> services.reviewPunishmentStats().showServerWide(viewer, days));
        return Command.SINGLE_SUCCESS;
    }

    private int perStaff(CommandContext<CommandSourceStack> ctx, OptionalInt days) {
        PlayerRef viewer = actor(ctx);
        Optional<PlayerRef> staff = targetByName(ctx, ctx.getArgument("staff", String.class));
        staff.ifPresent(
                member -> scheduler.async(() -> services.reviewPunishmentStats().showForStaff(viewer, member, days)));
        return Command.SINGLE_SUCCESS;
    }

    private static OptionalInt days(CommandContext<CommandSourceStack> ctx) {
        return OptionalInt.of(Math.min(IntegerArgumentType.getInteger(ctx, "days"), MAX_DAYS));
    }
}
