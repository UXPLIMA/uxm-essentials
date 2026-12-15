package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Location;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
abstract class AbstractTreeCommand extends ItemworldCommandSupport {

    private static final String PERMISSION = ItemworldPermissions.TREE_USE;
    private static final int REACH = 64;

    protected AbstractTreeCommand(
            ItemworldServices services, String literal, SubFeatureGroup group, String description) {
        super(services, literal, group, description);
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .then(treeTypeArgument().executes(this::run))
                .build();
    }

    public String description() {
        return describe();
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player self = player(ctx);
        if (self == null) {
            return Command.SINGLE_SUCCESS;
        }
        String arg = StringArgumentType.getString(ctx, "type");
        Optional<TreeType> resolved = resolveType(arg);
        if (resolved.isEmpty()) {
            reply(ctx, ItemworldMessageKey.TREE_UNKNOWN_TYPE, Map.of("type", arg));
            return Command.SINGLE_SUCCESS;
        }
        Block target = self.getTargetBlockExact(REACH);
        if (target == null) {
            reply(ctx, ItemworldMessageKey.TREE_NO_TARGET);
            return Command.SINGLE_SUCCESS;
        }
        grow(ctx, ref(self), target.getLocation().add(0, 1, 0), resolved.get());
        return Command.SINGLE_SUCCESS;
    }

    private void grow(CommandContext<CommandSourceStack> ctx, PlayerRef actor, Location loc, TreeType type) {
        String name = type.name().toLowerCase(Locale.ROOT);
        services.kernel().scheduler().onEntity(actor, () -> {
            World world = loc.getWorld();
            boolean ok = world != null && world.generateTree(loc, ThreadLocalRandom.current(), type);
            if (ok) {
                reply(ctx, ItemworldMessageKey.TREE_SPAWNED, Map.of("type", name));
                services.audit().grewTree(actor, name);
            } else {
                reply(ctx, ItemworldMessageKey.TREE_FAILED, Map.of("type", name));
            }
        });
    }

    protected abstract Optional<TreeType> resolveType(String arg);
}
