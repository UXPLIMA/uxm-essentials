package com.uxplima.uxmessentials.messaging.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.messaging.adapter.MessagingServices;
import com.uxplima.uxmessentials.messaging.adapter.inbound.gui.MessagingGuiViews;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MailCommand extends MessagingCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.MAIL_USE;
    private static final String SENDALL_PERMISSION = SocialPermissions.MAIL_SENDALL;

    private final MessagingGuiViews views;
    private final Supplier<List<PlayerRef>> elsewhere;

    public MailCommand(
            MessagingServices services,
            Messages messages,
            MessageSink sink,
            MessagingGuiViews views,
            Supplier<List<PlayerRef>> elsewhere) {
        super(services, messages, sink);
        this.views = Objects.requireNonNull(views, "views");
        this.elsewhere = Objects.requireNonNull(elsewhere, "elsewhere");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("mail")
                .requires(Gate.permission(PERMISSION))
                .executes(this::openGui)
                .then(Commands.literal("read").executes(this::read))
                .then(Commands.literal("clear").executes(this::clear))
                .then(Commands.literal("send")
                        .then(CommandSuggestions.playerArgument("player")
                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                        .executes(this::send))))
                .then(Commands.literal("sendall")
                        .requires(Gate.permission(SENDALL_PERMISSION))
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(this::sendAll)))
                .build();
    }

    @Override
    public String description() {
        return "Open your mailbox, or read, send or clear your persistent mail.";
    }

    private int openGui(CommandContext<CommandSourceStack> ctx) {
        Player reader = player(ctx);
        if (reader == null) {
            return 0;
        }
        views.openMailbox(reader, ref(reader));
        return Command.SINGLE_SUCCESS;
    }

    private int read(CommandContext<CommandSourceStack> ctx) {
        Player reader = player(ctx);
        if (reader != null) {
            services.readMail().read(ref(reader));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int clear(CommandContext<CommandSourceStack> ctx) {
        Player owner = player(ctx);
        if (owner != null) {
            services.clearMail().clear(ref(owner));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int send(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        MessageBody text = body(sender, ctx.getArgument("text", String.class));
        if (text == null) {
            return 0;
        }
        PlayerRef from = ref(sender);
        String name = ctx.getArgument("player", String.class);
        NameMatch match = services.players().matchByName(name);
        Optional<PlayerRef> recipient = match.player();
        if (recipient.isEmpty()) {
            MessageLine miss = match.miss(UNKNOWN_PLAYER, Map.of("player", name));
            notify(from, miss.key(), miss.args());
            return 0;
        }
        services.sendMail().send(from, recipient.get(), text);
        return Command.SINGLE_SUCCESS;
    }

    private int sendAll(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        MessageBody text = body(sender, ctx.getArgument("text", String.class));
        if (text == null) {
            return 0;
        }
        PlayerRef from = ref(sender);
        List<PlayerRef> recipients = onlineRecipients();
        services.scheduler().async(() -> {
            int stored = services.sendMailToAll().sendToAll(from, text, recipients);
            notify(from, MessagingMessageKey.MAIL_SENDALL_DONE, Map.of("count", Integer.toString(stored)));
        });
        return Command.SINGLE_SUCCESS;
    }

    private List<PlayerRef> onlineRecipients() {
        List<PlayerRef> recipients = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            recipients.add(BukkitRefs.toRef(online));
        }
        recipients.addAll(elsewhere.get());
        return List.copyOf(recipients);
    }
}
