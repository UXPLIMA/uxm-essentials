package com.uxplima.uxmessentials.bootstrap.command;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.application.permission.PermissionCatalog;
import com.uxplima.uxmessentials.shared.application.permission.PermissionCatalogRenderer;
import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PermissionsSubcommand {

    static final String EXPORT_FILE = "permissions.md";

    private static final String PERMISSION = SharedPermissions.ADMIN_PERMISSIONS;

    private static final String ARGUMENTS = "<area> [page]";

    private final Path dataFolder;
    private final Logger logger;
    private final CommandFeedback feedback;

    public PermissionsSubcommand(Path dataFolder, Logger logger, Messages messages) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("permissions")
                .requires(Gate.permission(PERMISSION))
                .executes(this::runAreas)
                .then(Commands.literal("export").executes(this::runExport))
                .then(Commands.argument("area", Args.token())
                        .suggests((ctx, builder) -> {
                            PermissionCatalog.areas().forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(context -> runArea(context, 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(
                                        context -> runArea(context, IntegerArgumentType.getInteger(context, "page")))));
    }

    private int runAreas(CommandContext<CommandSourceStack> context) {
        CommandSender sender = Sender.audience(context.getSource());
        feedback.send(
                sender,
                SharedMessageKey.ADMIN_PERMISSIONS_HEADER,
                Map.of("count", String.valueOf(PermissionCatalog.all().size())));
        PermissionCatalogRenderer.areas().forEach(line -> line(sender, line));
        feedback.send(sender, SharedMessageKey.ADMIN_PERMISSIONS_HINT, Map.of("args", ARGUMENTS));
        return Command.SINGLE_SUCCESS;
    }

    private int runArea(CommandContext<CommandSourceStack> context, int page) {
        CommandSender sender = Sender.audience(context.getSource());
        String asked = StringArgumentType.getString(context, "area");
        PermissionCatalogRenderer.Page rendered = PermissionCatalogRenderer.page(asked, page);
        if (rendered.empty()) {
            Optional<String> nearest = PermissionCatalogRenderer.suggest(asked);
            if (nearest.isPresent()) {
                feedback.send(
                        sender,
                        SharedMessageKey.ADMIN_CATALOG_DID_YOU_MEAN,
                        Map.of("area", asked, "nearest", nearest.get()));
            } else {
                feedback.send(sender, SharedMessageKey.ADMIN_PERMISSIONS_NO_AREA, Map.of("area", asked));
            }
            return 0;
        }
        feedback.send(
                sender,
                SharedMessageKey.ADMIN_PERMISSIONS_PAGE,
                Map.of(
                        "area", rendered.area(),
                        "page", String.valueOf(rendered.number()),
                        "pages", String.valueOf(rendered.of())));
        rendered.lines().forEach(line -> line(sender, line));
        return Command.SINGLE_SUCCESS;
    }

    private int runExport(CommandContext<CommandSourceStack> context) {
        CommandSender sender = Sender.audience(context.getSource());
        Path target = dataFolder.resolve(EXPORT_FILE);
        try {
            Files.createDirectories(dataFolder);
            Files.writeString(target, PermissionCatalogRenderer.markdown(), StandardCharsets.UTF_8);
        } catch (IOException failed) {
            logger.error("could not write the permission export to " + target, failed);
            feedback.send(sender, SharedMessageKey.ADMIN_CATALOG_WRITE_FAILED, Map.of("file", EXPORT_FILE));
            return 0;
        }
        feedback.send(
                sender,
                SharedMessageKey.ADMIN_PERMISSIONS_EXPORTED,
                Map.of("count", String.valueOf(PermissionCatalog.all().size()), "file", target.toString()));
        return Command.SINGLE_SUCCESS;
    }

    private void line(CommandSender sender, String line) {
        feedback.send(sender, SharedMessageKey.ADMIN_LINE, Map.of("line", line));
    }

    static List<String> areaLines() {
        return PermissionCatalogRenderer.areas();
    }
}
