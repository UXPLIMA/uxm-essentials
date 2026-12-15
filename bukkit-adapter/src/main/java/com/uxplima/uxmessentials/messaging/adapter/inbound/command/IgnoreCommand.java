package com.uxplima.uxmessentials.messaging.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.messaging.adapter.MessagingServices;
import com.uxplima.uxmessentials.messaging.adapter.inbound.gui.MessagingGuiViews;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IgnoreCommand extends MessagingCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.MSG_IGNORE;

    private final MessagingGuiViews views;

    public IgnoreCommand(MessagingServices services, Messages messages, MessageSink sink, MessagingGuiViews views) {
        super(services, messages, sink);
        this.views = Objects.requireNonNull(views, "views");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("ignore")
                .requires(Gate.permission(PERMISSION))
                .executes(this::openGui)
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Ignore a player's messages, or open your ignore list.";
    }

    private int openGui(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        views.openIgnore(sender, ref(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef owner = ref(sender);
        String name = ctx.getArgument("player", String.class);
        NameMatch match = services.players().matchByName(name);
        Optional<PlayerRef> target = match.player();
        if (target.isEmpty()) {
            MessageLine miss = match.miss(UNKNOWN_PLAYER, Map.of("player", name));
            notify(owner, miss.key(), miss.args());
            return 0;
        }
        services.ignore().ignore(owner, target.get());
        return Command.SINGLE_SUCCESS;
    }
}
