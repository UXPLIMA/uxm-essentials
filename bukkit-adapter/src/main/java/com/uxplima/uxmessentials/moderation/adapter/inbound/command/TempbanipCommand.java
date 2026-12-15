package com.uxplima.uxmessentials.moderation.adapter.inbound.command;

import java.util.Map;
import java.util.Optional;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.moderation.adapter.ModerationServices;
import com.uxplima.uxmessentials.moderation.application.BanIp;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.IpLiteral;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TempbanipCommand extends ModerationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.MODERATION_BANIP;

    public TempbanipCommand(ModerationServices services, Messages messages, MessageSink sink) {
        super(services, messages, sink);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("tempbanip")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("target")
                        .then(Commands.argument("duration", Args.token())
                                .executes(ctx -> run(ctx, Optional.empty()))
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(ctx -> run(ctx, optionalReason(ctx))))))
                .build();
    }

    @Override
    public String description() {
        return "Ban an IP for a duration.";
    }

    private int run(CommandContext<CommandSourceStack> ctx, Optional<String> reason) {
        PlayerRef actor = actor(ctx);
        String argument = ctx.getArgument("target", String.class);
        String duration = ctx.getArgument("duration", String.class);
        resolveTarget(ctx, argument, actor)
                .ifPresent(resolving -> offTick(
                        actor,
                        () -> resolving
                                .resolve()
                                .ifPresent(target -> services.tempBanIp().tempBanIp(actor, target, duration, reason))));
        return Command.SINGLE_SUCCESS;
    }

    private Optional<Resolving> resolveTarget(
            CommandContext<CommandSourceStack> ctx, String argument, PlayerRef actor) {
        Optional<String> ip = IpLiteral.canonical(argument);
        if (ip.isPresent()) {
            return ip.map(address -> () -> Optional.of(new BanIp.Target(address, Optional.empty())));
        }
        NameMatch match = services.targets().resolve(argument);
        Optional<PlayerRef> player = match.player();
        if (player.isEmpty()) {
            if (IpLiteral.malformedAddress(argument)) {
                notify(ctx, ModerationMessageKey.BANIP_INVALID_IP, Map.of());
            } else {
                MessageLine miss = match.miss(UNKNOWN_PLAYER, Map.of("player", argument));
                notify(ctx, miss.key(), miss.args());
            }
            return Optional.empty();
        }
        return player.map(found -> () -> byPlayer(actor, found));
    }

    private Optional<BanIp.Target> byPlayer(PlayerRef actor, PlayerRef player) {
        Optional<String> ip = services.repository().seen(player).flatMap(SeenRecord::lastIp);
        if (ip.isEmpty()) {
            tell(actor, ModerationMessageKey.SEENIP_NO_IP, Map.of("player", player.name()));
            return Optional.empty();
        }
        return Optional.of(new BanIp.Target(ip.get(), Optional.of(player.uuid())));
    }

    @FunctionalInterface
    private interface Resolving {
        Optional<BanIp.Target> resolve();
    }
}
