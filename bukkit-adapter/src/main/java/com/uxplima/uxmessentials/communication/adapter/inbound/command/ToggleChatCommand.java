package com.uxplima.uxmessentials.communication.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.communication.adapter.ChatLock;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ToggleChatCommand extends CommunicationCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.COMMUNICATION_TOGGLECHAT;

    private final ChatLock lock;
    private final Notifier notifier;

    public ToggleChatCommand(ChatLock lock, Notifier notifier, Messages messages) {
        super(messages);
        this.lock = Objects.requireNonNull(lock, "lock");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("togglechat")
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return "Lock or unlock public chat for non-staff.";
    }

    @Override
    public List<String> aliases() {
        return List.of("mutechat");
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        boolean nowLocked = lock.toggle();
        notifier.send(
                ref(sender), nowLocked ? CommunicationMessageKey.CHAT_LOCK_ON : CommunicationMessageKey.CHAT_LOCK_OFF);
        return Command.SINGLE_SUCCESS;
    }
}
