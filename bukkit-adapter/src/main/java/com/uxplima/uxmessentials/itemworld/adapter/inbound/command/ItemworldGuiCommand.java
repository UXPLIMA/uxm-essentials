package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.ItemworldHubMenu;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ItemworldGuiCommand implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.ITEMWORLD_GUI;

    private final ItemworldHubMenu view;
    private final Messages messages;
    private final MessageSink sink;

    public ItemworldGuiCommand(ItemworldHubMenu view, Messages messages, MessageSink sink) {
        this.view = Objects.requireNonNull(view, "view");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("itemworld")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("gui").executes(this::open))
                .executes(this::open)
                .build();
    }

    @Override
    public String description() {
        return "Open the itemworld utilities hub.";
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            PlayerRef console = PlayerRef.system(sender.getName());
            sink.deliver(console, messages.resolve(console, SharedMessageKey.COMMAND_PLAYERS_ONLY, Map.of()));
            return 0;
        }
        view.open(player);
        return Command.SINGLE_SUCCESS;
    }
}
