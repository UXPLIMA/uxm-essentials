package com.uxplima.uxmessentials.presence.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.presence.adapter.PresenceServices;
import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RealnameCommand extends PresenceCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.REALNAME_USE;
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final VisibleNetwork network;

    public RealnameCommand(PresenceServices services, Messages messages, Scheduler scheduler, VisibleNetwork network) {
        super(services, messages, scheduler);
        this.network = Objects.requireNonNull(network, "network");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("realname")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public List<String> aliases() {
        return List.of();
    }

    @Override
    public String description() {
        return "Look up a player's real name.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String query = StringArgumentType.getString(ctx, "player");
        scheduler.onGlobal(() -> {
            VisibleNameMatch.Found found = VisibleNameMatch.find(sender, query, network);
            if (found instanceof VisibleNameMatch.Here(Player match)) {
                String display = PLAIN.serialize(match.displayName());
                String name = match.getName();
                replyOnSenderThread(
                        sender,
                        () -> feedback.send(
                                sender, PresenceMessageKey.REALNAME_RESULT, Map.of("display", display, "name", name)));
            } else if (found instanceof VisibleNameMatch.Elsewhere(OnlinePlayer online)) {
                String name = online.player().name();
                replyOnSenderThread(
                        sender,
                        () -> feedback.send(
                                sender, PresenceMessageKey.REALNAME_RESULT, Map.of("display", name, "name", name)));
            } else {
                scheduler.async(() -> findStored(sender, query));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void findStored(CommandSender sender, String query) {
        List<PlayerRef> owners;
        try {
            owners = services.nickOwners().of(query);
        } catch (RuntimeException unreachable) {
            owners = List.of();
        }
        if (owners.isEmpty()) {
            replyOnSenderThread(
                    sender, () -> feedback.send(sender, PresenceMessageKey.REALNAME_NOT_FOUND, Map.of("query", query)));
            return;
        }
        String name = owners.getFirst().name();
        replyOnSenderThread(
                sender,
                () -> feedback.send(
                        sender, PresenceMessageKey.REALNAME_RESULT, Map.of("display", query, "name", name)));
    }
}
