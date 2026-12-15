package com.uxplima.uxmessentials.staff.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.StaffServices;
import com.uxplima.uxmessentials.staff.adapter.inbound.gui.StaffPlayerMenu;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffListCommand extends StaffCommandSupport implements CommandRegistration {

    private static final String PERMISSION = EnforcementPermissions.STAFF_LIST;
    private static final String STAFF_MEMBER_NODE = SocialPermissions.STAFF_MEMBER;

    private final Scheduler scheduler;
    private final Server server;
    private final Messages messages;
    private final MessageSink sink;
    private final StaffPlayerMenu playerMenu;
    private final VisibleNetwork network;

    public StaffListCommand(
            StaffServices services,
            Messages messages,
            Scheduler scheduler,
            Server server,
            MessageSink sink,
            StaffPlayerMenu playerMenu,
            VisibleNetwork network) {
        super(services, messages);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.playerMenu = Objects.requireNonNull(playerMenu, "playerMenu");
        this.network = Objects.requireNonNull(network, "network");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("stafflist")
                .requires(Gate.permission(PERMISSION))
                .executes(this::open)
                .build();
    }

    @Override
    public String description() {
        return "List who is currently online and on staff.";
    }

    public void open(Player sender, PlayerRef looker) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(looker, "looker");
        scheduler.onGlobal(() -> openRoster(sender, looker));
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef lookerRef = ref(sender);
        scheduler.onGlobal(() -> openRoster(sender, lookerRef));
        return Command.SINGLE_SUCCESS;
    }

    private void openRoster(Player sender, PlayerRef lookerRef) {
        List<PlayerRef> roster = server.getOnlinePlayers().stream()
                .filter(sender::canSee)
                .filter(online -> online.hasPermission(STAFF_MEMBER_NODE))
                .map(BukkitRefs::toRef)
                .collect(Collectors.toCollection(ArrayList::new));
        for (OnlinePlayer elsewhere : network.staffElsewhere(sender)) {
            roster.add(elsewhere.player());
        }
        if (roster.isEmpty()) {
            sink.deliver(lookerRef, messages.resolve(lookerRef, StaffMessageKey.STAFF_LIST_EMPTY, Map.of()));
            return;
        }
        playerMenu.openList(sender, roster);
    }
}
