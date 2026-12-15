package com.uxplima.uxmessentials.presence.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.presence.adapter.PresenceServices;
import com.uxplima.uxmessentials.presence.adapter.inbound.gui.PresenceSettingsView;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceSettingsCommand extends PresenceCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.PRESENCESETTINGS_USE;

    private final PresenceSettingsView view;

    public PresenceSettingsCommand(
            PresenceServices services, Messages messages, Scheduler scheduler, PresenceSettingsView view) {
        super(services, messages, scheduler);
        this.view = Objects.requireNonNull(view, "view");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("presencesettings")
                .requires(Gate.permission(PERMISSION))
                .executes(this::open)
                .build();
    }

    @Override
    public String description() {
        return "Open your personal presence settings panel.";
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        view.open(sender, ref(sender));
        return Command.SINGLE_SUCCESS;
    }
}
