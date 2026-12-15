package com.uxplima.uxmessentials.invrollback.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotExporter;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotListView;
import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotTeleporter;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.InvrollbackMessageKey;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.OffTickNames;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InvrestoreCommand implements CommandRegistration {

    private static final String RESTORE_PERMISSION = EnforcementPermissions.INVROLLBACK_RESTORE;
    private static final String EXPORT_PERMISSION = EnforcementPermissions.INVROLLBACK_EXPORT;
    private static final String TELEPORT_PERMISSION = EnforcementPermissions.INVROLLBACK_TELEPORT;

    private final SnapshotListView listView;
    private final SnapshotExporter exporter;
    private final SnapshotTeleporter teleporter;
    private final SnapshotRepository repository;
    private final Messages messages;
    private final MessageSink messageSink;
    private final CommandFeedback feedback;
    private final OffTickNames names;

    public InvrestoreCommand(
            SnapshotListView listView,
            SnapshotExporter exporter,
            SnapshotTeleporter teleporter,
            SnapshotRepository repository,
            PlayerLookup lookup,
            Scheduler scheduler,
            Messages messages,
            MessageSink messageSink) {
        this.listView = Objects.requireNonNull(listView, "listView");
        this.exporter = Objects.requireNonNull(exporter, "exporter");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.messageSink = Objects.requireNonNull(messageSink, "messageSink");
        this.feedback = new CommandFeedback(messages);
        this.names = new OffTickNames(
                Objects.requireNonNull(lookup, "lookup"), Objects.requireNonNull(scheduler, "scheduler"), feedback);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("invrestore")
                .requires(Gate.permission(RESTORE_PERMISSION)
                        .or(Gate.permission(EXPORT_PERMISSION))
                        .or(Gate.permission(TELEPORT_PERMISSION)))
                .executes(ctx -> usage(ctx, "invrestore", "<player>", description()))
                .then(Commands.literal("export")
                        .requires(Gate.permission(EXPORT_PERMISSION))
                        .executes(ctx ->
                                usage(ctx, "invrestore export", "<player> <index>", "Export an inventory snapshot"))
                        .then(indexed("invrestore export", "Export an inventory snapshot", this::exportSnapshot)))
                .then(Commands.literal("tp")
                        .requires(Gate.permission(TELEPORT_PERMISSION))
                        .executes(
                                ctx -> usage(ctx, "invrestore tp", "<player> <index>", "Teleport to snapshot location"))
                        .then(indexed("invrestore tp", "Teleport to snapshot location", this::teleportSnapshot)))
                .then(Commands.argument("player", Args.token())
                        .requires(Gate.permission(RESTORE_PERMISSION))
                        .suggests(CommandSuggestions.onlinePlayers())
                        .executes(this::open))
                .build();
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> indexed(
            String command, String desc, Command<CommandSourceStack> action) {
        return Commands.argument("player", Args.token())
                .suggests(CommandSuggestions.onlinePlayers())
                .executes(ctx -> usage(ctx, command, "<player> <index>", desc))
                .then(Commands.argument("index", IntegerArgumentType.integer(1)).executes(action));
    }

    private int usage(CommandContext<CommandSourceStack> ctx, String command, String usage, String description) {
        feedback.usage(Sender.audience(ctx.getSource()), command, usage, description);
        return 0;
    }

    @Override
    public String description() {
        return "Open the inventory-snapshot restore GUI for a player, or export/teleport a chosen snapshot.";
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player staff)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "player");
        PlayerRef staffRef = BukkitRefs.toRef(staff);
        names.resolve(
                staff,
                name,
                SharedMessageKey.COMMAND_UNKNOWN_PLAYER,
                target -> names.onSenderThread(staff, () -> listView.open(staffRef, target)));
        return Command.SINGLE_SUCCESS;
    }

    private int exportSnapshot(CommandContext<CommandSourceStack> ctx) {
        return withSnapshot(ctx, exporter::export);
    }

    private int teleportSnapshot(CommandContext<CommandSourceStack> ctx) {
        return withSnapshot(ctx, teleporter::teleport);
    }

    private int withSnapshot(CommandContext<CommandSourceStack> ctx, SnapshotAction action) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player staff)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "player");
        int index = IntegerArgumentType.getInteger(ctx, "index");
        PlayerRef staffRef = BukkitRefs.toRef(staff);
        names.resolve(staff, name, SharedMessageKey.COMMAND_UNKNOWN_PLAYER, targetRef -> {
            List<Snapshot> snapshots = repository.list(targetRef.uuid());
            if (index < 1 || index > snapshots.size()) {
                messageSink.deliver(
                        staffRef,
                        messages.resolve(
                                staffRef,
                                InvrollbackMessageKey.INVROLLBACK_SNAPSHOT_NOT_FOUND,
                                Map.of("player", targetRef.name(), "index", Integer.toString(index))));
                return;
            }
            action.run(staffRef, targetRef, snapshots.get(index - 1));
        });
        return Command.SINGLE_SUCCESS;
    }

    @FunctionalInterface
    private interface SnapshotAction {
        void run(PlayerRef staff, PlayerRef target, Snapshot snapshot);
    }
}
