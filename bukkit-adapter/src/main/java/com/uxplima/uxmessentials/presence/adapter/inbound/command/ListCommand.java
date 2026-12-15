package com.uxplima.uxmessentials.presence.adapter.inbound.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.presence.adapter.PresenceServices;
import com.uxplima.uxmessentials.presence.adapter.inbound.gui.OnlinePlayerListView;
import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.VisibleNetwork;
import com.uxplima.uxmessentials.shared.application.permission.SocialPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ListCommand extends PresenceCommandSupport implements CommandRegistration {

    private static final String PERMISSION = SocialPermissions.LIST_USE;
    private static final MessageKey LIST_PLAYERS = PresenceMessageKey.LIST_PLAYERS;

    private final Messages messages;
    private final @Nullable OnlinePlayerListView listView;
    private final VisibleNetwork network;

    public ListCommand(PresenceServices services, Messages messages, Scheduler scheduler) {
        this(services, messages, scheduler, null, VisibleNetwork.NONE);
    }

    public ListCommand(
            PresenceServices services,
            Messages messages,
            Scheduler scheduler,
            @Nullable OnlinePlayerListView listView,
            VisibleNetwork network) {
        super(services, messages, scheduler);
        this.messages = messages;
        this.listView = listView;
        this.network = Objects.requireNonNull(network, "network");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("list")
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public List<String> aliases() {
        return List.of("who", "online", "playerlist");
    }

    @Override
    public String description() {
        return "List online players.";
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return listView == null ? Optional.empty() : Optional.of(this::runGui);
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        scheduler.onGlobal(() -> {
            List<String> names = collectVisibleNames(sender);
            String joined = String.join(", ", names);
            Map<String, String> placeholders = Map.of("count", String.valueOf(names.size()), "players", joined);
            replyOnSenderThread(sender, () -> feedback.send(sender, LIST_PLAYERS, placeholders));
        });
        return Command.SINGLE_SUCCESS;
    }

    private int runGui(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (listView == null || !(sender instanceof Player viewer)) {
            return run(ctx);
        }
        PlayerRef viewerRef = BukkitRefs.toRef(viewer);
        scheduler.onGlobal(() -> {
            List<OnlinePlayerListView.Entry> roster = collectVisibleEntries(viewer, viewerRef);
            scheduler.onEntity(viewerRef, () -> listView.open(viewer, viewerRef, roster));
        });
        return Command.SINGLE_SUCCESS;
    }

    private List<String> collectVisibleNames(CommandSender sender) {
        Player viewer = sender instanceof Player player ? player : null;
        List<String> names = Bukkit.getOnlinePlayers().stream()
                .filter(target -> viewer == null || viewer.canSee(target))
                .map(Player::getName)
                .collect(Collectors.toCollection(ArrayList::new));
        names.addAll(network.namesElsewhere(sender));
        names.sort(Comparator.naturalOrder());
        return names;
    }

    private List<OnlinePlayerListView.Entry> collectVisibleEntries(Player viewer, PlayerRef viewerRef) {
        String online = messages.resolve(viewerRef, PresenceMessageKey.LIST_GUI_STATUS_ONLINE, Map.of());
        List<Player> visible = Bukkit.getOnlinePlayers().stream()
                .filter(viewer::canSee)
                .sorted(Comparator.comparing(Player::getName))
                .collect(Collectors.toList());
        List<OnlinePlayerListView.Entry> entries = new ArrayList<>(visible.size());
        for (Player target : visible) {
            entries.add(new OnlinePlayerListView.Entry(
                    target.getUniqueId(), target.getName(), target.getWorld().getName(), online));
        }
        for (OnlinePlayer elsewhere : network.elsewhere(viewer)) {
            entries.add(new OnlinePlayerListView.Entry(
                    elsewhere.player().uuid(), elsewhere.player().name(), elsewhere.server(), online));
        }
        entries.sort(Comparator.comparing(entry -> entry.name().toLowerCase(Locale.ROOT)));
        return entries;
    }
}
