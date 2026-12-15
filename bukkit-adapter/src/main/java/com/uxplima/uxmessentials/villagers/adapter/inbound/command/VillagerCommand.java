package com.uxplima.uxmessentials.villagers.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.villagers.adapter.inbound.gui.VillagerManagerView;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerFollowService;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VillagerCommand implements CommandRegistration {

    private static final String USE_PERMISSION = ContentPermissions.VILLAGERS_USE;

    private static final int REACH = 5;

    private final @Nullable String managerPermission;
    private final @Nullable VillagerManagerView managerView;
    private final @Nullable String protectPermission;
    private final @Nullable VillagerProtectToggle protectToggle;
    private final @Nullable String followPermission;
    private final @Nullable VillagerFollowService followService;
    private final CommandFeedback feedback;

    public VillagerCommand(
            @Nullable String managerPermission,
            @Nullable VillagerManagerView managerView,
            @Nullable String protectPermission,
            @Nullable VillagerProtectToggle protectToggle,
            @Nullable String followPermission,
            @Nullable VillagerFollowService followService,
            Messages messages) {
        this.managerPermission = managerPermission;
        this.managerView = managerView;
        this.protectPermission = protectPermission;
        this.protectToggle = protectToggle;
        this.followPermission = followPermission;
        this.followService = followService;
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("villager")
                .requires(Gate.permission(USE_PERMISSION))
                .executes(this::help);
        if (managerView != null && managerPermission != null) {
            String permission = managerPermission;
            root.then(Commands.literal("manager")
                    .requires(Gate.permission(permission))
                    .executes(this::openManager));
        }
        if (protectToggle != null && protectPermission != null) {
            String permission = protectPermission;
            root.then(Commands.literal("protect")
                    .requires(Gate.permission(permission))
                    .executes(this::toggleProtect));
        }
        if (followService != null && followPermission != null) {
            String permission = followPermission;
            root.then(Commands.literal("follow")
                    .requires(Gate.permission(permission))
                    .executes(this::toggleFollow));
        }
        return root.build();
    }

    @Override
    public String description() {
        return "Manage the villager you are looking at (/villager manager, /villager protect, /villager follow).";
    }

    private int help(CommandContext<CommandSourceStack> ctx) {
        boolean anyEnabled = managerView != null || protectToggle != null || followService != null;
        feedback.send(
                Sender.audience(ctx.getSource()),
                anyEnabled ? VillagersMessageKey.VILLAGERS_USAGE : VillagersMessageKey.VILLAGERS_NONE_ENABLED);
        return Command.SINGLE_SUCCESS;
    }

    private int openManager(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        openManager(player);
        return Command.SINGLE_SUCCESS;
    }

    public void openManager(Player player) {
        Objects.requireNonNull(player, "player");
        VillagerManagerView view = Objects.requireNonNull(managerView, "managerView");
        Villager target = targetVillager(player);
        if (target == null) {
            feedback.send(player, VillagersMessageKey.VILLAGERS_MANAGER_NO_TARGET);
            return;
        }
        view.open(player, BukkitRefs.toRef(player), target);
    }

    private int toggleProtect(CommandContext<CommandSourceStack> ctx) {
        VillagerProtectToggle toggle = Objects.requireNonNull(protectToggle, "protectToggle");
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        Villager target = targetVillager(player);
        if (target == null) {
            feedback.send(player, VillagersMessageKey.VILLAGERS_PROTECT_NO_TARGET);
            return Command.SINGLE_SUCCESS;
        }
        toggle.toggle(player, BukkitRefs.toRef(player), target);
        return Command.SINGLE_SUCCESS;
    }

    private int toggleFollow(CommandContext<CommandSourceStack> ctx) {
        VillagerFollowService follow = Objects.requireNonNull(followService, "followService");
        CommandSender sender = Sender.audience(ctx.getSource());
        if (!(sender instanceof Player player)) {
            feedback.send(sender, SharedMessageKey.COMMAND_PLAYERS_ONLY);
            return 0;
        }
        Villager target = targetVillager(player);
        if (target == null) {
            feedback.send(player, VillagersMessageKey.VILLAGERS_FOLLOW_NO_TARGET);
            return Command.SINGLE_SUCCESS;
        }
        follow.toggle(player, BukkitRefs.toRef(player), target);
        return Command.SINGLE_SUCCESS;
    }

    private static @Nullable Villager targetVillager(Player player) {
        Entity looked = player.getTargetEntity(REACH);
        if (looked instanceof Villager villager) {
            return villager;
        }
        Villager nearest = null;
        double nearestDistanceSquared = Double.MAX_VALUE;
        for (Entity nearby : player.getNearbyEntities(REACH, REACH, REACH)) {
            if (nearby instanceof Villager villager) {
                double distanceSquared = villager.getLocation().distanceSquared(player.getLocation());
                if (distanceSquared < nearestDistanceSquared) {
                    nearestDistanceSquared = distanceSquared;
                    nearest = villager;
                }
            }
        }
        return nearest;
    }
}
