package com.uxplima.uxmessentials.teleport.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.World;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.teleport.adapter.TeleportRefs;
import com.uxplima.uxmessentials.teleport.adapter.TeleportServices;
import com.uxplima.uxmessentials.teleport.application.CrossServerStaffTeleport.Named;
import com.uxplima.uxmessentials.teleport.application.StaffTeleportGate;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AdminTpCommand extends TeleportCommandSupport implements CommandRegistration {

    public enum Pull {
        GO,
        BRING
    }

    private final String literal;
    private final String permission;
    private final String description;
    private final Pull pull;
    private final boolean overridesToggle;
    private final StaffTeleportGate gate;

    public AdminTpCommand(
            TeleportServices services,
            Messages messages,
            String literal,
            String permission,
            String description,
            Pull pull,
            boolean overridesToggle) {
        super(services, messages);
        this.literal = Objects.requireNonNull(literal, "literal");
        this.permission = Objects.requireNonNull(permission, "permission");
        this.description = Objects.requireNonNull(description, "description");
        this.pull = Objects.requireNonNull(pull, "pull");
        this.overridesToggle = overridesToggle;
        this.gate = new StaffTeleportGate(services.flags(), services.notifier());
    }

    private static final String POSITION_PERMISSION = TeleportPermissions.TP_POSITION;

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        var player = Commands.argument("player", PlayerArgument.player())
                .suggests(CommandSuggestions.singlePlayerTarget())
                .executes(this::run);
        if (pull == Pull.GO) {
            player.then(Commands.argument("destination", PlayerArgument.player())
                    .suggests(CommandSuggestions.singlePlayerTarget())
                    .executes(this::runBetweenPlayers));
        }
        var root =
                Commands.literal(literal).requires(Gate.permission(permission)).then(player);
        if (pull == Pull.GO) {
            root.then(Commands.literal("at")
                    .requires(Gate.permission(POSITION_PERMISSION))
                    .then(Commands.argument("player", PlayerArgument.player())
                            .suggests(CommandSuggestions.singlePlayerTarget())
                            .then(positionArguments(this::runTargetPosition))));
            root.then(Commands.argument("x", DoubleArgumentType.doubleArg())
                    .requires(Gate.permission(POSITION_PERMISSION))
                    .then(Commands.argument("y", DoubleArgumentType.doubleArg())
                            .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                    .executes(ctx -> runPosition(ctx, null))
                                    .then(Commands.argument("world", Args.token())
                                            .executes(ctx ->
                                                    runPosition(ctx, ctx.getArgument("world", String.class)))))));
        }
        return root.build();
    }

    @Override
    public String description() {
        return description;
    }

    private int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        if (services.crossServerStaff().enabled() && resolveHere(ctx, "player").isEmpty()) {
            Optional<String> elsewhere = typedName(ctx, "player");
            if (elsewhere.isPresent()) {
                if (pull == Pull.GO) {
                    services.crossServerStaff().goTo(ref(sender), elsewhere.get());
                } else {
                    services.crossServerStaff()
                            .move(ref(sender), Named.elsewhere(elsewhere.get()), Named.here(sender.getName()));
                }
                return Command.SINGLE_SUCCESS;
            }
        }
        Optional<Player> target = resolveTarget(ctx);
        if (target.isEmpty()) {
            unknown(ctx, "player");
            return 0;
        }
        move(sender, target.get());
        return Command.SINGLE_SUCCESS;
    }

    private void move(Player sender, Player target) {
        PlayerRef actor = ref(sender);
        PlayerRef subject = ref(target);
        Position actorPosition = TeleportRefs.positionOf(sender);
        services.scheduler().onEntity(subject, () -> {
            Player live = org.bukkit.Bukkit.getPlayer(subject.uuid());
            if (live == null || !live.isOnline() || !gate.admits(actor, subject, overridesToggle)) {
                return;
            }
            if (pull == Pull.GO) {
                hop(actor, TeleportRefs.positionOf(live));
            } else {
                hop(subject, actorPosition);
            }
            services.notifier().send(actor, TeleportMessageKey.TP_DONE);
        });
    }

    private void hop(PlayerRef who, Position to) {
        services.executor().teleport(who, Destination.at(to), TeleportKind.ADMIN);
    }

    private int runBetweenPlayers(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        if (services.crossServerStaff().enabled()) {
            Optional<Named> subjectName = nameHereOrTyped(ctx, "player");
            Optional<Named> destinationName = nameHereOrTyped(ctx, "destination");
            boolean bothHere = resolveHere(ctx, "player").isPresent()
                    && resolveHere(ctx, "destination").isPresent();
            if (!bothHere && subjectName.isPresent() && destinationName.isPresent()) {
                services.crossServerStaff().move(actor(ctx), subjectName.get(), destinationName.get());
                return Command.SINGLE_SUCCESS;
            }
        }
        Optional<Player> subject = resolveTarget(ctx, "player");
        Optional<Player> destination = resolveTarget(ctx, "destination");
        if (subject.isEmpty() || destination.isEmpty()) {
            unknown(ctx, subject.isEmpty() ? "player" : "destination");
            return 0;
        }
        PlayerRef subjectRef = ref(subject.get());
        PlayerRef destinationRef = ref(destination.get());
        PlayerRef feedbackActor = actor(ctx);
        services.scheduler().onEntity(subjectRef, () -> {
            if (!gate.admits(feedbackActor, subjectRef, overridesToggle)) {
                return;
            }
            services.scheduler().onEntity(destinationRef, () -> {
                Player live = org.bukkit.Bukkit.getPlayer(destinationRef.uuid());
                if (live != null && live.isOnline() && gate.admits(feedbackActor, destinationRef, overridesToggle)) {
                    hop(subjectRef, TeleportRefs.positionOf(live));
                    services.notifier().send(feedbackActor, TeleportMessageKey.TP_DONE);
                }
            });
        });
        return Command.SINGLE_SUCCESS;
    }

    private static Optional<Named> nameHereOrTyped(CommandContext<CommandSourceStack> ctx, String argument) {
        Optional<Player> here = resolveHere(ctx, argument);
        return here.isPresent()
                ? Optional.of(Named.here(here.get().getName()))
                : typedName(ctx, argument).map(Named::elsewhere);
    }

    private int runTargetPosition(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Optional<Player> subject = resolveTarget(ctx, "player");
        if (subject.isEmpty()) {
            unknown(ctx, "player");
            return 0;
        }
        Position destination = explicitPosition(ctx);
        if (destination == null) {
            return 0;
        }
        hop(ref(subject.get()), destination);
        services.notifier().send(actor(ctx), TeleportMessageKey.TP_DONE);
        return Command.SINGLE_SUCCESS;
    }

    private int runPosition(CommandContext<CommandSourceStack> ctx, @Nullable String worldName) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Optional<WorldRef> world = targetWorld(sender, worldName);
        if (world.isEmpty()) {
            services.notifier().send(ref(sender), TeleportMessageKey.SPAWN_UNRESOLVED);
            return 0;
        }
        org.bukkit.Location facing = TeleportRefs.location(sender);
        Position to = new Position(
                world.get(),
                ctx.getArgument("x", Double.class),
                ctx.getArgument("y", Double.class),
                ctx.getArgument("z", Double.class),
                facing.getYaw(),
                facing.getPitch());
        hop(ref(sender), to);
        services.notifier().send(ref(sender), TeleportMessageKey.TP_DONE);
        return Command.SINGLE_SUCCESS;
    }

    private Optional<WorldRef> targetWorld(Player sender, @Nullable String worldName) {
        if (worldName == null) {
            return Optional.of(BukkitRefs.toRef(sender.getWorld()));
        }
        World world = org.bukkit.Bukkit.getWorld(worldName);
        return world == null ? Optional.empty() : Optional.of(BukkitRefs.toRef(world));
    }

    private Optional<Player> resolveTarget(CommandContext<CommandSourceStack> ctx) {
        return resolveTarget(ctx, "player");
    }

    private Optional<Player> resolveTarget(CommandContext<CommandSourceStack> ctx, String argument) {
        return resolveHere(ctx, argument);
    }

    private void unknown(CommandContext<CommandSourceStack> ctx, String argument) {
        services.notifier()
                .send(actor(ctx), PlayerArgument.miss(ctx, argument, SharedMessageKey.COMMAND_UNKNOWN_PLAYER));
    }
}
