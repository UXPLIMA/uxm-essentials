package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.security.adapter.NetworkClientBrands;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClientInfoCommand extends SecurityCommandSupport implements CommandRegistration {

    public static final String PERMISSION = EnforcementPermissions.SECURITY_CLIENTINFO;

    private final NetworkClientBrands registry;
    private final PlayerLookup lookup;

    public ClientInfoCommand(
            NetworkClientBrands registry,
            PlayerLookup lookup,
            Scheduler scheduler,
            Messages messages,
            MessageSink sink) {
        super(scheduler, messages, sink);
        this.registry = Objects.requireNonNull(registry, "registry");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("clientinfo")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "Show the client brand a player reported.";
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String name = ctx.getArgument("player", String.class);
        scheduler.async(() -> report(sender, name));
        return Command.SINGLE_SUCCESS;
    }

    private void report(CommandSender sender, String name) {
        NameMatch match = lookup.matchByName(name);
        Optional<PlayerRef> target = match.player();
        if (target.isEmpty()) {
            MessageLine miss = match.miss(SharedMessageKey.COMMAND_UNKNOWN_PLAYER, Map.of("player", name));
            notifySender(sender, miss.key(), miss.args());
            return;
        }
        PlayerRef found = target.get();
        var unused = registry.brandOf(found).thenAccept(brand -> tell(sender, found, brand));
    }

    private void tell(CommandSender sender, PlayerRef found, Optional<String> brand) {
        if (brand.isEmpty()) {
            notifySender(sender, SecurityMessageKey.SECURITY_CLIENT_UNKNOWN, Map.of("player", found.name()));
            return;
        }
        notifySender(
                sender, SecurityMessageKey.SECURITY_CLIENT_INFO, Map.of("player", found.name(), "brand", brand.get()));
    }
}
