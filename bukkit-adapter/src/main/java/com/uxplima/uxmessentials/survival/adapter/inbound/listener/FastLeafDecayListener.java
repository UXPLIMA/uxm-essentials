package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.survival.application.SurvivalConfig.LeafDecay;
import com.uxplima.uxmessentials.survival.domain.BlockPos;
import com.uxplima.uxmessentials.survival.domain.LeafDecaySweep;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FastLeafDecayListener implements Listener {

    private static final int SUPPORT_DISTANCE = 6;

    private static final int MAX_LEAVES = 512;

    private final LeafDecay config;
    private final Scheduler scheduler;
    private final LeafDecaySweep sweep;

    public FastLeafDecayListener(LeafDecay config, Scheduler scheduler) {
        this.config = Objects.requireNonNull(config, "config");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.sweep = new LeafDecaySweep(config.radius(), SUPPORT_DISTANCE, MAX_LEAVES);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block origin = event.getBlock();
        if (Tag.LOGS.isTagged(origin.getType())) {
            scheduleSweep(origin);
        }
    }

    private void scheduleSweep(Block origin) {
        World world = origin.getWorld();
        BlockPos start = new BlockPos(origin.getX(), origin.getY(), origin.getZ());
        Position region = BukkitRefs.toPosition(origin.getLocation());
        Runnable task = () -> decay(world, start);
        if (config.delayTicks() <= 0) {
            scheduler.onRegion(region, task);
        } else {
            Duration delay = Duration.ofMillis(config.delayTicks() * 50L);
            scheduler.asyncAfter(delay, () -> scheduler.onRegion(region, task));
        }
    }

    private void decay(World world, BlockPos origin) {
        List<BlockPos> leaves = sweep.unsupportedLeaves(
                origin,
                pos -> Tag.LOGS.isTagged(
                        world.getBlockAt(pos.x(), pos.y(), pos.z()).getType()),
                pos -> isDecayableLeaf(world.getBlockAt(pos.x(), pos.y(), pos.z())));
        for (BlockPos pos : leaves) {
            world.getBlockAt(pos.x(), pos.y(), pos.z()).breakNaturally();
        }
    }

    private static boolean isDecayableLeaf(Block block) {
        return Tag.LEAVES.isTagged(block.getType())
                && block.getBlockData() instanceof Leaves leaf
                && !leaf.isPersistent();
    }
}
