package com.uxplima.uxmessentials.homes.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.homes.adapter.HomeServices;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.homes.domain.HomesMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandSuggestions;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.OffTickNames;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.command.Args;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeCommand extends HomeCommandSupport implements CommandRegistration {

    private static final String USE_PERMISSION = DestinationPermissions.HOME_USE;
    private static final String VISIT_PERMISSION = DestinationPermissions.HOME_VISIT;
    private static final String INVITE_PERMISSION = DestinationPermissions.HOME_INVITE;
    private static final String ADMIN_PERMISSION = DestinationPermissions.HOME_ADMIN;
    private static final String SETSERVER_PERMISSION = DestinationPermissions.HOME_SETSERVER;

    private final Scheduler scheduler;
    private final OffTickNames names;

    public HomeCommand(HomeServices services, Messages messages, Scheduler scheduler) {
        super(services, messages);
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.names = new OffTickNames(services.players(), scheduler, feedback);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("home")
                .requires(Gate.permission(USE_PERMISSION))
                .executes(this::open)
                .then(targetSlotSub("visit", VISIT_PERMISSION, this::runVisit))
                .then(targetSlotSub("invite", INVITE_PERMISSION, this::runInvite))
                .then(targetSlotSub("uninvite", INVITE_PERMISSION, this::runUninvite))
                .then(adminSubtree())
                .then(Commands.literal("setserver")
                        .requires(Gate.permission(SETSERVER_PERMISSION))
                        .then(Commands.argument("from", Args.token())
                                .then(Commands.argument("to", Args.token()).executes(this::runSetServer))))
                .build();
    }

    @Override
    public String description() {
        return "Open and manage your homes.";
    }

    private LiteralArgumentBuilder<CommandSourceStack> targetSlotSub(
            String literal, String permission, SlotAction action) {
        return Commands.literal(literal)
                .requires(Gate.permission(permission))
                .then(CommandSuggestions.playerArgument("player")
                        .executes(ctx -> action.run(ctx, HomeSlot.of(0)))
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                .executes(ctx -> action.run(ctx, slotArg(ctx)))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> adminSubtree() {
        return Commands.literal("admin")
                .requires(Gate.permission(ADMIN_PERMISSION))
                .then(CommandSuggestions.playerArgument("player")
                        .then(Commands.literal("list").executes(this::runAdminList))
                        .then(withSlot(Commands.literal("del"), this::runAdminDelete))
                        .then(withSlot(Commands.literal("tp"), this::runAdminTeleport))
                        .then(withOptionalSlot(
                                Commands.literal("set"), this::runAdminSetWithSlot, this::runAdminSetDefaultSlot))
                        .then(Commands.literal("clear").executes(this::runAdminClear))
                        .then(withSlot(Commands.literal("info"), this::runAdminInfo)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> withSlot(
            LiteralArgumentBuilder<CommandSourceStack> verb, Command<CommandSourceStack> action) {
        RequiredArgumentBuilder<CommandSourceStack, Integer> slot =
                Commands.argument("slot", IntegerArgumentType.integer(1)).executes(action);
        return verb.then(slot);
    }

    private LiteralArgumentBuilder<CommandSourceStack> withOptionalSlot(
            LiteralArgumentBuilder<CommandSourceStack> verb,
            Command<CommandSourceStack> withSlot,
            Command<CommandSourceStack> withoutSlot) {
        RequiredArgumentBuilder<CommandSourceStack, Integer> slot =
                Commands.argument("slot", IntegerArgumentType.integer(1)).executes(withSlot);
        return verb.executes(withoutSlot).then(slot);
    }

    private int open(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        services.homeList().open(sender);
        return Command.SINGLE_SUCCESS;
    }

    private int runVisit(CommandContext<CommandSourceStack> ctx, HomeSlot slot) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef actor = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, resolved -> services.visitHome().visit(actor, resolved, slot));
        return Command.SINGLE_SUCCESS;
    }

    private int runSetServer(CommandContext<CommandSourceStack> ctx) {
        PlayerRef actor = CommandFeedback.refOf(Sender.audience(ctx.getSource()));
        String from = ctx.getArgument("from", String.class);
        String to = ctx.getArgument("to", String.class);
        scheduler.async(() -> services.setHomeServer().rename(actor, from, to));
        return Command.SINGLE_SUCCESS;
    }

    private int runInvite(CommandContext<CommandSourceStack> ctx, HomeSlot slot) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef owner = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, resolved -> services.inviteToHome().invite(owner, slot, resolved));
        return Command.SINGLE_SUCCESS;
    }

    private int runUninvite(CommandContext<CommandSourceStack> ctx, HomeSlot slot) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef owner = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, resolved -> services.uninviteFromHome().uninvite(owner, slot, resolved));
        return Command.SINGLE_SUCCESS;
    }

    private int runAdminList(CommandContext<CommandSourceStack> ctx) {
        return dispatchOfflineTarget(ctx, target -> services.homeAdmin().list(refOf(ctx), target));
    }

    private int runAdminDelete(CommandContext<CommandSourceStack> ctx) {
        return dispatchOfflineTarget(ctx, target -> services.homeAdmin().delete(refOf(ctx), target, slotArg(ctx)));
    }

    private int runAdminTeleport(CommandContext<CommandSourceStack> ctx) {
        return dispatchOfflineTarget(ctx, target -> services.homeAdmin().teleport(refOf(ctx), target, slotArg(ctx)));
    }

    private int runAdminSetWithSlot(CommandContext<CommandSourceStack> ctx) {
        return runAdminSet(ctx, slotArg(ctx));
    }

    private int runAdminSetDefaultSlot(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(sender.getLocation(), "location"));
        PlayerRef actor = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, target -> {
            HomeSet set = services.repository().load(target);
            java.util.OptionalInt maxOpt =
                    set.all().stream().mapToInt(h -> h.slot().index()).max();
            int nextIndex = maxOpt.isPresent() ? maxOpt.getAsInt() + 1 : 0;
            HomeSlot slot = HomeSlot.of(nextIndex);
            services.homeAdmin().setHome(actor, target, slot, at);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int runAdminSet(CommandContext<CommandSourceStack> ctx, HomeSlot slot) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        Position at = BukkitRefs.toPosition(Objects.requireNonNull(sender.getLocation(), "location"));
        PlayerRef actor = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, target -> services.homeAdmin().setHome(actor, target, slot, at));
        return Command.SINGLE_SUCCESS;
    }

    private int runAdminClear(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef actor = ref(sender);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, target -> services.homeAdmin().clearAll(actor, target));
        return Command.SINGLE_SUCCESS;
    }

    private int runAdminInfo(CommandContext<CommandSourceStack> ctx) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        PlayerRef actor = ref(sender);
        HomeSlot slot = slotArg(ctx);
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, target -> services.homeAdmin().info(actor, target, slot));
        return Command.SINGLE_SUCCESS;
    }

    private int dispatchOfflineTarget(
            CommandContext<CommandSourceStack> ctx, java.util.function.Consumer<PlayerRef> verb) {
        Player sender = player(ctx);
        if (sender == null) {
            return 0;
        }
        String name = ctx.getArgument("player", String.class);
        resolveOffTick(sender, name, verb);
        return Command.SINGLE_SUCCESS;
    }

    private void resolveOffTick(Player sender, String name, java.util.function.Consumer<PlayerRef> then) {
        names.resolve(sender, name, HomesMessageKey.HOME_ADMIN_TARGET_UNKNOWN, then);
    }

    private PlayerRef refOf(CommandContext<CommandSourceStack> ctx) {
        return ref((Player) Sender.audience(ctx.getSource()));
    }

    private static HomeSlot slotArg(CommandContext<CommandSourceStack> ctx) {
        return HomeSlot.of(ctx.getArgument("slot", Integer.class) - 1);
    }

    @FunctionalInterface
    private interface SlotAction {
        int run(CommandContext<CommandSourceStack> ctx, HomeSlot slot);
    }
}
