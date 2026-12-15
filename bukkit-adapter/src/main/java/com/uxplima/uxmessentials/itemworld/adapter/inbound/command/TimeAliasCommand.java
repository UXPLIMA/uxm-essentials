package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.Map;
import java.util.function.Supplier;

import org.bukkit.World;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.itemworld.domain.TimeSpec;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TimeAliasCommand extends ItemworldCommandSupport implements CommandRegistration {

    private final String permission;
    private final Supplier<TimeSpec> spec;

    private TimeAliasCommand(
            ItemworldServices services, String literal, String permission, String help, Supplier<TimeSpec> spec) {
        super(services, literal, SubFeatureGroup.TIME_WEATHER, help);
        this.permission = java.util.Objects.requireNonNull(permission, "permission");
        this.spec = java.util.Objects.requireNonNull(spec, "spec");
    }

    public static TimeAliasCommand day(ItemworldServices services) {
        return new TimeAliasCommand(
                services, "day", ItemworldPermissions.TIME_ALIAS, "Set the time to day.", TimeSpec::day);
    }

    public static TimeAliasCommand night(ItemworldServices services) {
        return new TimeAliasCommand(
                services, "night", ItemworldPermissions.TIME_ALIAS, "Set the time to night.", TimeSpec::night);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(permission))
                .executes(this::run)
                .build();
    }

    @Override
    public String description() {
        return describe();
    }

    private int run(CommandContext<CommandSourceStack> ctx) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        World world = player.getWorld();
        TimeSpec resolved = spec.get();
        services.kernel().scheduler().onGlobal(() -> {
            world.setTime(resolved.ticks());
            reply(
                    ctx,
                    ItemworldMessageKey.TIME_SET,
                    Map.of("world", world.getName(), "ticks", String.valueOf(world.getTime())));
        });
        return Command.SINGLE_SUCCESS;
    }
}
