package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.IpLiteral;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UnbanipCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_BANIP;

    public UnbanipCommand(ModerationServices services, Messages messages, MessageSink sink) {
        super(services, messages, sink);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("unbanip")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.argument("ip", Args.token()).executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Lift an IP ban.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        String typed = ctx.getArgument("ip", String.class);
        PlayerRef actor = actor(ctx);
        String ip = IpLiteral.canonical(typed).orElse(typed);
        offTick(actor, () -> services.unbanIp().unbanIp(actor, ip, typed));
        return Command.SINGLE_SUCCESS;
    }
}
