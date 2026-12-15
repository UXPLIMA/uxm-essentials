package com.uxplima.uxmessentials.itemworld.adapter.inbound.command;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.uxplima.uxmessentials.itemworld.adapter.ItemworldServices;
import com.uxplima.uxmessentials.itemworld.adapter.inbound.gui.EntityCountMenu;
import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import com.uxplima.uxmlib.command.Gate;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class EntityCountCommand extends ItemworldCommandSupport implements CommandRegistration {

    private static final String PERMISSION = ItemworldPermissions.ENTITYCOUNT_USE;
    private static final int DEFAULT_RADIUS = 64;
    private static final int MAX_RADIUS = 256;

    private final @Nullable EntityCountMenu listView;

    public EntityCountCommand(ItemworldServices services) {
        this(services, null);
    }

    public EntityCountCommand(ItemworldServices services, @Nullable EntityCountMenu listView) {
        super(services, "entitycount", SubFeatureGroup.MOB_ENTITY, "Count nearby entities by type.");
        this.listView = listView;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal(literal())
                .requires(Gate.permission(PERMISSION))
                .executes(ctx -> run(ctx, DEFAULT_RADIUS))
                .then(Commands.argument("radius", IntegerArgumentType.integer(1))
                        .executes(ctx -> dispatch(ctx, IntegerArgumentType.getInteger(ctx, "radius"))))
                .build();
    }

    private int dispatch(CommandContext<CommandSourceStack> ctx, int requested) {
        return listView == null ? run(ctx, requested) : runGui(ctx, requested);
    }

    @Override
    public String description() {
        return describe();
    }

    @Override
    public Optional<Command<CommandSourceStack>> guiRoot() {
        return listView == null ? Optional.empty() : Optional.of(ctx -> runGui(ctx, DEFAULT_RADIUS));
    }

    private int run(CommandContext<CommandSourceStack> ctx, int requested) {
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        int radius = Math.min(requested, MAX_RADIUS);
        services.kernel().scheduler().onEntity(ref(player), () -> count(ctx, player, radius));
        return Command.SINGLE_SUCCESS;
    }

    private int runGui(CommandContext<CommandSourceStack> ctx, int requested) {
        EntityCountMenu view = listView;
        if (view == null) {
            return run(ctx, requested);
        }
        if (!enabled(ctx)) {
            return Command.SINGLE_SUCCESS;
        }
        Player player = player(ctx);
        if (player == null) {
            return Command.SINGLE_SUCCESS;
        }
        int radius = Math.min(requested, MAX_RADIUS);
        services.kernel().scheduler().onEntity(ref(player), () -> countGui(view, player, radius));
        return Command.SINGLE_SUCCESS;
    }

    private void count(CommandContext<CommandSourceStack> ctx, Player player, int radius) {
        Map<EntityType, Integer> tally = tally(player, radius);
        if (tally.isEmpty()) {
            reply(ctx, ItemworldMessageKey.ENTITYCOUNT_NONE, Map.of("radius", String.valueOf(radius)));
            return;
        }
        int total = tally.values().stream().mapToInt(Integer::intValue).sum();
        reply(
                ctx,
                ItemworldMessageKey.ENTITYCOUNT_HEADER,
                Map.of("total", String.valueOf(total), "radius", String.valueOf(radius)));
        tally.entrySet().stream()
                .sorted(Map.Entry.<EntityType, Integer>comparingByValue().reversed())
                .forEach(entry -> reply(
                        ctx,
                        ItemworldMessageKey.ENTITYCOUNT_ENTRY,
                        Map.of("type", entry.getKey().getKey().toString(), "count", String.valueOf(entry.getValue()))));
    }

    private void countGui(EntityCountMenu view, Player player, int radius) {
        List<EntityCountMenu.Tally> sorted = tally(player, radius).entrySet().stream()
                .sorted(Map.Entry.<EntityType, Integer>comparingByValue().reversed())
                .map(e -> new EntityCountMenu.Tally(
                        e.getKey().getKey().getKey(),
                        e.getValue(),
                        iconMaterial(e.getKey()).name()))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        view.open(player, sorted, radius);
    }

    private static Map<EntityType, Integer> tally(Player player, int radius) {
        Map<EntityType, Integer> tally = new EnumMap<>(EntityType.class);
        for (Entity nearby : player.getNearbyEntities(radius, radius, radius)) {
            tally.merge(nearby.getType(), 1, Integer::sum);
        }
        return tally;
    }

    private static Material iconMaterial(EntityType type) {
        try {
            return Material.valueOf(type.name() + "_SPAWN_EGG");
        } catch (IllegalArgumentException noEgg) {
            return type.isSpawnable() ? Material.EGG : Material.PAPER;
        }
    }
}
