package com.uxplima.uxmessentials.bootstrap.command;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.migration.adapter.DataDirBackupSnapshot;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BackupCommand implements CommandRegistration {

    private static final String LITERAL = "backup";
    private static final String PERMISSION = SharedPermissions.ADMIN_BACKUP;
    private static final String DESCRIPTION = "Snapshot the plugin's data directory on demand.";

    private final DataDirBackupSnapshot snapshot;

    private final Scheduler scheduler;
    private final Logger log;
    private final CommandFeedback feedback;

    public BackupCommand(DataDirBackupSnapshot snapshot, Scheduler scheduler, Logger log, Messages messages) {
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(LITERAL)
                .requires(Gate.permission(PERMISSION))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return DESCRIPTION;
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        feedback.send(sender, SharedMessageKey.ADMIN_BACKUP_STARTED);
        scheduler.async(() -> takeOffTick(sender));
        return Command.SINGLE_SUCCESS;
    }

    private void takeOffTick(CommandSender sender) {
        try {
            DataDirBackupSnapshot.Snapshot result = snapshot.takeSnapshot();
            Path location = result.location();
            scheduler.onGlobal(() -> {
                feedback.send(sender, SharedMessageKey.ADMIN_BACKUP_DONE, Map.of("location", location.toString()));
                feedback.send(sender, SharedMessageKey.ADMIN_BACKUP_SCOPE);
            });
        } catch (RuntimeException failure) {
            log.error("on-demand data backup failed", failure);
            scheduler.onGlobal(() -> feedback.send(sender, SharedMessageKey.ADMIN_BACKUP_FAILED));
        }
    }
}
