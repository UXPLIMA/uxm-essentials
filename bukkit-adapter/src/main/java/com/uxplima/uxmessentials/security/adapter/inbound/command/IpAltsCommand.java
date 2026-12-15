package com.uxplima.uxmessentials.security.adapter.inbound.command;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.security.application.FindAlts;
import com.uxplima.uxmessentials.security.domain.SecurityMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.AltGroup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IpAltsCommand extends SecurityCommandSupport implements CommandRegistration {

    public static final String PERMISSION = EnforcementPermissions.SECURITY_ALTS;

    private final FindAlts findAlts;
    private final PlayerLookup lookup;

    public IpAltsCommand(
            FindAlts findAlts, PlayerLookup lookup, Scheduler scheduler, Messages messages, MessageSink sink) {
        super(scheduler, messages, sink);
        this.findAlts = Objects.requireNonNull(findAlts, "findAlts");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("ipalts")
                .requires(Gate.permission(PERMISSION))
                .then(CommandSuggestions.playerArgument("player").executes(this::run))
                .build();
    }

    @Override
    public String description() {
        return "List the accounts that share an IP with a player.";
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
        AltGroup group = findAlts.find(found.uuid());
        List<String> altNames = distinctAltNames(group, found.name());
        if (altNames.isEmpty()) {
            notifySender(sender, SecurityMessageKey.SECURITY_ALTS_NONE, Map.of("player", found.name()));
            return;
        }
        notifySender(
                sender,
                SecurityMessageKey.SECURITY_ALTS_HEADER,
                Map.of("player", found.name(), "count", Integer.toString(altNames.size())));
        for (String altName : altNames) {
            notifySender(sender, SecurityMessageKey.SECURITY_ALTS_ENTRY, Map.of("alt", altName));
        }
    }

    private List<String> distinctAltNames(AltGroup group, String queriedName) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> names = new ArrayList<>();
        for (UUID alt : group.alts()) {
            String altName = nameOf(alt);
            if (altName.equalsIgnoreCase(queriedName)) {
                continue;
            }
            if (seen.add(altName.toLowerCase(Locale.ROOT))) {
                names.add(altName);
            }
        }
        return names;
    }

    private String nameOf(UUID account) {
        return lookup.findByUuid(account).map(PlayerRef::name).orElse(account.toString());
    }
}
