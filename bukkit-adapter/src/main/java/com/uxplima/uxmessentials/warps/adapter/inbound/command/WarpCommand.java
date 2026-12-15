package com.uxplima.uxmessentials.warps.adapter.inbound.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.warps.adapter.WarpServices;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpCommand extends WarpCommandSupport implements CommandRegistration {

    private static final String PERMISSION = DestinationPermissions.WARP_USE;
    private static final String OTHERS_PERMISSION = DestinationPermissions.WARP_OTHERS;
    private static final String LOCK_PERMISSION = DestinationPermissions.WARP_LOCK;
    private static final String PASSWORD_PERMISSION = DestinationPermissions.WARP_PASSWORD;
    private static final String EDIT_PERMISSION = DestinationPermissions.WARP_EDIT;
    private static final String LIST_PERMISSION = DestinationPermissions.WARP_LIST;
    private static final String SET_PERMISSION = DestinationPermissions.WARP_SET;
    private static final String DELETE_PERMISSION = DestinationPermissions.WARP_DELETE;
    private static final String INFO_PERMISSION = DestinationPermissions.WARP_INFO;
    private static final String MOVE_PERMISSION = DestinationPermissions.WARP_MOVE;
    private static final String SETSERVER_PERMISSION = DestinationPermissions.WARP_SETSERVER;

    private final Supplier<ListDisplayMode> displayMode;

    public WarpCommand(WarpServices services, Messages messages, Supplier<ListDisplayMode> displayMode) {
        super(services, messages);
        this.displayMode = Objects.requireNonNull(displayMode, "displayMode");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("warp")
                .requires(Gate.permission(PERMISSION))
                .then(Commands.literal("list")
                        .requires(Gate.permission(LIST_PERMISSION))
                        .executes(this::runList))
                .then(Commands.literal("create")
                        .requires(Gate.permission(SET_PERMISSION))
                        .then(Commands.argument("name", Args.token())
                                .executes(this::runSet)
                                .then(Commands.literal("at").then(explicitPositionArguments(this::runSetAt)))))
                .then(explicitPositionNode("createat", SET_PERMISSION, this::runSetAt))
                .then(Commands.literal("set")
                        .requires(Gate.permission(SET_PERMISSION))
                        .then(Commands.argument("name", Args.token()).executes(this::runSet)))
                .then(Commands.literal("del")
                        .requires(Gate.permission(DELETE_PERMISSION))
                        .then(warpNameArgument().executes(this::runDelete)))
                .then(Commands.literal("info")
                        .requires(Gate.permission(INFO_PERMISSION))
                        .then(warpNameArgument().executes(this::runInfo)))
                .then(Commands.literal("move")
                        .requires(Gate.permission(MOVE_PERMISSION))
                        .then(warpNameArgument()
                                .executes(this::runMove)
                                .then(Commands.literal("at").then(explicitPositionArguments(this::runMoveAt)))))
                .then(explicitPositionNode("moveat", MOVE_PERMISSION, this::runMoveAt))
                .then(Commands.literal("setserver")
                        .requires(Gate.permission(SETSERVER_PERMISSION))
                        .then(Commands.literal("all")
                                .executes(this::runSetServerAllHere)
                                .then(Commands.argument("server", Args.token())
                                        .executes(
                                                ctx -> runSetServerAll(ctx, ctx.getArgument("server", String.class)))))
                        .then(warpNameArgument()
                                .executes(this::runSetServerHere)
                                .then(Commands.argument("server", Args.token())
                                        .executes(ctx -> runSetServer(ctx, ctx.getArgument("server", String.class))))))
                .then(Commands.literal("lock")
                        .requires(Gate.permission(LOCK_PERMISSION))
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.forPlayer(this::usableWarpNames))
                                .executes(this::toggleLock)))
                .then(Commands.literal("password")
                        .requires(Gate.permission(PASSWORD_PERMISSION))
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.forPlayer(this::usableWarpNames))
                                .executes(this::setPasswordClear)
                                .then(Commands.argument("password", Args.token())
                                        .executes(this::setPassword))))
                .then(Commands.literal("rate")
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.forPlayer(this::usableWarpNames))
                                .then(Commands.argument(
                                                "rating",
                                                com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(1.0, 5.0))
                                        .executes(this::rateWarp))))
                .then(Commands.literal("rating")
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.forPlayer(this::usableWarpNames))
                                .executes(this::getWarpRating)))
                .then(Commands.literal("editor")
                        .requires(Gate.permission(EDIT_PERMISSION))
                        .executes(this::openWarpManager)
                        .then(Commands.argument("name", Args.token())
                                .suggests(CommandSuggestions.forPlayer(this::usableWarpNames))
                                .executes(this::openWarpEditor)))
                .then(warpNameArgument()
                        .executes(this::run)
                        .then(Commands.argument("arg", Args.token())
                                .suggests(CommandSuggestions.onlinePlayers())
                                .executes(this::runWithArg)))
                .build();
    }

    @Override
    public String description() {
        return "Teleport to a server warp; list, create, delete, move, lock, edit or inspect warps.";
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return Optional.of(this::runList);
    }

    private int openWarpManager(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        if (services.managerView() != null) {
            services.managerView().open(sender, ref(sender));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int openWarpEditor(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String name = ctx.getArgument("name", String.class);
        if (!services.repository().exists(WarpName.of(name))) {
            feedback.send(sender, WarpsMessageKey.WARP_NOT_FOUND, Map.of("warp", name));
            return 0;
        }
        if (services.editorView() != null) {
            services.editorView().open(sender, ref(sender), name, null);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        services.useWarp().use(ref(sender), WarpName.of(ctx.getArgument("name", String.class)));
        return Command.SINGLE_SUCCESS;
    }

    private int runWithArg(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String warpName = ctx.getArgument("name", String.class);
        String arg = ctx.getArgument("arg", String.class);

        if (sender.hasPermission(OTHERS_PERMISSION)) {
            NameMatch match = services.players().matchOnlineByName(arg);
            Optional<PlayerRef> target = match.player();
            if (target.isPresent()) {
                services.useWarp().useFor(ref(sender), target.get(), WarpName.of(warpName));
                return Command.SINGLE_SUCCESS;
            }
            Optional<OnlinePlayer> away = PlayerArgument.elsewhere(ctx.getSource(), arg);
            if (away.isPresent()) {
                feedback.send(
                        sender,
                        SharedMessageKey.COMMAND_TARGET_ELSEWHERE,
                        Map.of(
                                "player",
                                away.get().player().name(),
                                "server",
                                away.get().server()));
                return 0;
            }
            if (!guardedByPassword(warpName)) {
                feedback.send(sender, match.miss(SharedMessageKey.COMMAND_UNKNOWN_PLAYER, Map.of("player", arg)));
                return 0;
            }
        }

        services.useWarp().use(ref(sender), WarpName.of(warpName), arg);
        return Command.SINGLE_SUCCESS;
    }

    private boolean guardedByPassword(String name) {
        return services.repository()
                .find(WarpName.of(name))
                .flatMap(Warp::password)
                .isPresent();
    }

    private int runList(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player viewer)) {
            return runChatList(ctx);
        }
        if (displayMode.get() == ListDisplayMode.CHAT) {
            return runChatList(ctx);
        }
        PlayerRef viewerRef = ref(viewer);
        List<Warp> warps = services.listWarps().available(viewerRef);
        services.warpMenu().open(viewer, viewerRef, warps);
        return Command.SINGLE_SUCCESS;
    }

    private int runChatList(CommandContext<CommandSourceStack> ctx) {
        services.listWarps().list(actor(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private int runSet(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        WarpName name = WarpName.of(ctx.getArgument("name", String.class));
        services.setWarp().set(ref(sender), name, position(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int runDelete(CommandContext<CommandSourceStack> ctx) {
        services.delWarp().delete(actor(ctx), WarpName.of(ctx.getArgument("name", String.class)));
        return Command.SINGLE_SUCCESS;
    }

    private int runInfo(CommandContext<CommandSourceStack> ctx) {
        services.warpInfo().show(actor(ctx), WarpName.of(ctx.getArgument("name", String.class)));
        return Command.SINGLE_SUCCESS;
    }

    private int runMove(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        WarpName name = WarpName.of(ctx.getArgument("name", String.class));
        services.moveWarp().move(ref(sender), name, position(sender));
        return Command.SINGLE_SUCCESS;
    }

    private int runSetServer(CommandContext<CommandSourceStack> ctx, String server) {
        PlayerRef actor = actor(ctx);
        WarpName name = WarpName.of(ctx.getArgument("name", String.class));
        services.scheduler().async(() -> services.setWarpServer().set(actor, name, server));
        return Command.SINGLE_SUCCESS;
    }

    private int runSetServerHere(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        WarpName name = WarpName.of(ctx.getArgument("name", String.class));
        services.scheduler().async(() -> services.setWarpServer().setHere(actor, name));
        return Command.SINGLE_SUCCESS;
    }

    private int runSetServerAllHere(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = actor(ctx);
        services.scheduler().async(() -> services.setWarpServer().setAllHere(actor));
        return Command.SINGLE_SUCCESS;
    }

    private int runSetServerAll(CommandContext<CommandSourceStack> ctx, String server) {
        PlayerRef actor = actor(ctx);
        services.scheduler().async(() -> services.setWarpServer().setAll(actor, server));
        return Command.SINGLE_SUCCESS;
    }

    private int toggleLock(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String warpName = ctx.getArgument("name", String.class);
        Optional<Warp> opt = services.repository().find(WarpName.of(warpName));
        if (opt.isEmpty()) {
            services.warpInfo().show(actor(ctx), WarpName.of(warpName));
            return 0;
        }
        Warp warp = opt.get();
        Warp updated = warp.withLocked(!warp.isLocked());
        services.repository().save(updated);

        feedback.send(
                sender,
                WarpsMessageKey.WARP_LOCK_TOGGLED,
                Map.of("warp", warpName, "state", Boolean.toString(updated.isLocked())));
        return Command.SINGLE_SUCCESS;
    }

    private int setPasswordClear(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String warpName = ctx.getArgument("name", String.class);
        Optional<Warp> opt = services.repository().find(WarpName.of(warpName));
        if (opt.isEmpty()) {
            services.warpInfo().show(actor(ctx), WarpName.of(warpName));
            return 0;
        }
        Warp warp = opt.get();
        Warp updated = warp.withPassword(Optional.empty());
        services.repository().save(updated);

        feedback.send(sender, WarpsMessageKey.WARP_PASSWORD_CLEARED, Map.of("warp", warpName));
        return Command.SINGLE_SUCCESS;
    }

    private int setPassword(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String warpName = ctx.getArgument("name", String.class);
        String password = ctx.getArgument("password", String.class);
        Optional<Warp> opt = services.repository().find(WarpName.of(warpName));
        if (opt.isEmpty()) {
            services.warpInfo().show(actor(ctx), WarpName.of(warpName));
            return 0;
        }
        Warp warp = opt.get();
        Warp updated = warp.withPassword(Optional.of(password));
        services.repository().save(updated);

        feedback.send(sender, WarpsMessageKey.WARP_PASSWORD_SET, Map.of("warp", warpName, "password", password));
        return Command.SINGLE_SUCCESS;
    }

    private int rateWarp(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String warpName = ctx.getArgument("name", String.class);
        double rating = ctx.getArgument("rating", Double.class);

        if (!services.repository().exists(WarpName.of(warpName))) {
            feedback.send(sender, WarpsMessageKey.WARP_NOT_FOUND, Map.of("warp", warpName));
            return 0;
        }
        PlayerRef who = ref(sender);
        services.scheduler().async(() -> {
            services.repository().rate(WarpName.of(warpName), who.uuid(), rating);
            onPlayer(
                    who,
                    () -> feedback.send(
                            sender,
                            WarpsMessageKey.WARP_RATED,
                            Map.of("warp", warpName, "rating", Double.toString(rating))));
        });
        return Command.SINGLE_SUCCESS;
    }

    private int getWarpRating(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        String warpName = ctx.getArgument("name", String.class);

        if (!services.repository().exists(WarpName.of(warpName))) {
            feedback.send(sender, WarpsMessageKey.WARP_NOT_FOUND, Map.of("warp", warpName));
            return 0;
        }
        PlayerRef who = actor(ctx);
        services.scheduler().async(() -> {
            double avg = services.repository().averageRating(WarpName.of(warpName));
            onPlayer(
                    who,
                    () -> feedback.send(
                            sender, WarpsMessageKey.WARP_RATING, Map.of("warp", warpName, "rating", oneDecimal(avg))));
        });
        return Command.SINGLE_SUCCESS;
    }

    private static String oneDecimal(double value) {
        return java.math.BigDecimal.valueOf(value)
                .setScale(1, java.math.RoundingMode.HALF_UP)
                .toPlainString();
    }

    private LiteralArgumentBuilder<CommandSourceStack> explicitPositionNode(
            String literal, String permission, Command<CommandSourceStack> action) {
        return Commands.literal(literal)
                .requires(Gate.permission(permission))
                .then(Commands.argument("name", Args.token()).then(explicitPositionArguments(action)));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> explicitPositionArguments(
            Command<CommandSourceStack> action) {
        return Commands.argument("world", Args.token())
                .suggests(CommandSuggestions.loadedWorlds())
                .then(Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("y", DoubleArgumentType.doubleArg())
                                .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                        .executes(action))));
    }

    private int runSetAt(CommandContext<CommandSourceStack> ctx) {
        Position at = explicitPosition(ctx);
        if (at == null) {
            return 0;
        }
        services.setWarp().set(actor(ctx), WarpName.of(ctx.getArgument("name", String.class)), at);
        return Command.SINGLE_SUCCESS;
    }

    private int runMoveAt(CommandContext<CommandSourceStack> ctx) {
        Position at = explicitPosition(ctx);
        if (at == null) {
            return 0;
        }
        services.moveWarp().move(actor(ctx), WarpName.of(ctx.getArgument("name", String.class)), at);
        return Command.SINGLE_SUCCESS;
    }

    private @org.jspecify.annotations.Nullable Position explicitPosition(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        World world = sender.getServer().getWorld(ctx.getArgument("world", String.class));
        double x = ctx.getArgument("x", Double.class);
        double y = ctx.getArgument("y", Double.class);
        double z = ctx.getArgument("z", Double.class);
        if (world == null) {
            feedback.send(
                    sender,
                    com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey.COMMAND_UNKNOWN_WORLD,
                    Map.of("world", ctx.getArgument("world", String.class)));
            return null;
        }
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            feedback.send(
                    sender, com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey.COMMAND_INVALID_POSITION);
            return null;
        }
        return Position.of(BukkitRefs.toRef(world), x, y, z);
    }
}
