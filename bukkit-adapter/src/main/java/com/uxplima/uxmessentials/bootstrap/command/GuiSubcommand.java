package com.uxplima.uxmessentials.bootstrap.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementGuiRegistry;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.ManagementHubView;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.GuiMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GuiSubcommand {

    private static final String PERMISSION_GUI = SharedPermissions.GUI;

    private final ManagementGuiRegistry registry;
    private final ManagementHubView hub;
    private final Permissions permissions;
    private final CommandFeedback feedback;

    public GuiSubcommand(
            ManagementGuiRegistry registry, ManagementHubView hub, Permissions permissions, Messages messages) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.hub = Objects.requireNonNull(hub, "hub");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("gui").requires(Gate.permission(PERMISSION_GUI)).executes(this::runGui);
    }

    public Command<CommandSourceStack> opener() {
        return this::runGui;
    }

    private int runGui(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY, Map.of());
            return 0;
        }
        PlayerRef viewer = BukkitRefs.toRef(player);
        if (registry.entriesFor(viewer, permissions).isEmpty()) {
            feedback.send(sender, GuiMessageKey.HUB_EMPTY, Map.of());
            return Command.SINGLE_SUCCESS;
        }
        hub.open(player, viewer);
        return Command.SINGLE_SUCCESS;
    }
}
