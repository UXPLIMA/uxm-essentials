package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.List;
import java.util.Map;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerTargets;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NukeCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.NUKE_USE;
    private static final int REACH = 64;
    private static final int[][] OFFSETS = {
        {0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}, {5, 0}, {-5, 0}, {0, 5}, {0, -5}
    };

    public NukeCommand(ItemworldServices services) {
        super(services, "nuke", SubFeatureGroup.ADMIN_FUN, "Rain lightning over an area.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .executes(this::runSelf)
                .then(PlayerTargets.players("player").executes(this::runTargets))
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    @Override
    public List<String> aliases() {
        return List.of();
    }

    private int runSelf(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player self = player(ctx);
        if (self == null) {
            return Command.SINGLE_SUCCESS;
        }
        nukeAt(ctx, self, self, true);
        return Command.SINGLE_SUCCESS;
    }

    private int runTargets(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        PlayerRef actor = actor(ctx);
        List<Player> targets = PlayerTargets.resolveAll(ctx, "player");
        if (targets.isEmpty()) {
            MessageLine miss = PlayerArgument.miss(ctx, "player", ItemworldMessageKey.UNKNOWN_TARGET);
            reply(ctx, miss.key(), miss.args());
            return Command.SINGLE_SUCCESS;
        }
        for (Player target : targets) {
            nukeAt(ctx, actor, target, false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void nukeAt(CommandContext<CommandSourceStack> ctx, Player actor, Player at, boolean aimAtLook) {
        nukeAt(ctx, ref(actor), at, aimAtLook);
    }

    private void nukeAt(CommandContext<CommandSourceStack> ctx, PlayerRef actorRef, Player at, boolean aimAtLook) {
        String label = at.getName();
        boolean self = actorRef.equals(ref(at));
        services.kernel().scheduler().onEntity(ref(at), () -> {
            Location centre = aimAtLook ? lookCentre(at) : selfLocation(at);
            for (Location point : strikePoints(centre)) {
                at.getWorld().strikeLightning(point);
            }
            if (aimAtLook) {
                reply(ctx, ItemworldMessageKey.NUKE_DONE_SELF, Map.of());
            } else {
                reply(ctx, ItemworldMessageKey.NUKE_DONE, Map.of("target", label));
            }
            services.audit()
                    .nuked(actorRef, self ? java.util.Optional.empty() : java.util.Optional.of(BukkitRefs.toRef(at)));
        });
    }

    private static List<Location> strikePoints(Location centre) {
        java.util.List<Location> points = new java.util.ArrayList<>(OFFSETS.length);
        for (int[] offset : OFFSETS) {
            points.add(centre.clone().add(offset[0], 0, offset[1]));
        }
        return points;
    }

    private static Location lookCentre(Player self) {
        org.bukkit.block.@org.jspecify.annotations.Nullable Block targetBlock = self.getTargetBlockExact(REACH);
        if (targetBlock != null) {
            return targetBlock.getLocation();
        }
        Location eye = self.getEyeLocation();
        return eye.add(eye.getDirection().multiply(REACH));
    }

    private static Location selfLocation(Player player) {
        return java.util.Objects.requireNonNull(player.getLocation(), "player location");
    }
}
