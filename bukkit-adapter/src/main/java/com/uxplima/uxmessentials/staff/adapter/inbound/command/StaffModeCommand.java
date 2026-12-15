package com.uxplima.uxmessentials.staff.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.StaffActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.shared.network.StaffActionFrame.Action;
import com.uxplima.uxmessentials.staff.adapter.StaffServices;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffModeCommand extends StaffCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.STAFF_MODE;

    private final Scheduler scheduler;
    private final PlayerLookup players;
    private final BooleanSupplier running;
    private final VisibleNetwork network;
    private final StaffActions actions;

    public StaffModeCommand(
            StaffServices services,
            Messages messages,
            Scheduler scheduler,
            PlayerLookup players,
            BooleanSupplier running,
            VisibleNetwork network,
            StaffActions actions) {
        super(services, messages);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.running = Objects.requireNonNull(running, "running");
        this.network = Objects.requireNonNull(network, "network");
        this.actions = Objects.requireNonNull(actions, "actions");
    }

    public RemoteSyncListener listener() {
        return StaffActions.listener(
                actions.serverId(),
                Action.STAFF_MODE,
                frame -> toggle(new PlayerRef(frame.target(), frame.targetName())));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("staffmode")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::toggleOther))
                .executes(this::toggleSelf)
                .build();
    }

    @Override
    public String description() {
        return "Toggle staff mode.";
    }

    private int toggleSelf(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        toggle(ref(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int toggleOther(CommandContext<CommandSourceStack> ctx) {
        String name = ctx.getArgument("player", String.class);
        CommandSender sender = Sender.audience(ctx.getSource());
        NameMatch match = players.matchOnlineByName(name);
        Optional<PlayerRef> target = match.player();
        if (target.isPresent()) {
            toggle(target.get());
            return Command.SINGLE_SUCCESS;
        }
        Optional<OnlinePlayer> elsewhere = network.findElsewhere(name, sender);
        if (elsewhere.isPresent()) {
            OnlinePlayer remote = elsewhere.get();
            if (running.getAsBoolean()) {
                actions.send(Action.STAFF_MODE, remote.server(), remote.player(), sender.getName(), Map.of());
            }
            return Command.SINGLE_SUCCESS;
        }
        feedback.send(sender, match.miss(SharedMessageKey.COMMAND_UNKNOWN_PLAYER, Map.of("player", name)));
        return 0;
    }

    private void toggle(PlayerRef who) {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.onEntity(who, () -> {
            if (services.store().isActive(who)) {
                services.exit().exit(who);
            } else {
                services.enter().enter(who);
            }
        });
    }
}
