package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.survival.adapter.inbound.listener.AutoDropsPipeline.Stages;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AutoDropsListener implements Listener {

    private final AutoDropsPipeline pipeline;
    private final Scheduler scheduler;
    private final boolean transferXp;

    public AutoDropsListener(AutoDropsPipeline pipeline, Scheduler scheduler, boolean transferXp) {
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.transferXp = transferXp;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || !event.isDropItems()) {
            return;
        }
        Block block = event.getBlock();
        if (SurvivalBlocks.hasBlockEntity(block)) {
            return;
        }
        Stages stages = pipeline.stagesFor(player);
        if (!stages.anyActive()) {
            return;
        }
        List<ItemStack> drops =
                new ArrayList<>(block.getDrops(player.getInventory().getItemInMainHand()));
        event.setDropItems(false);
        if (stages.pickup() && transferXp && event.getExpToDrop() > 0) {
            player.giveExp(event.getExpToDrop());
            event.setExpToDrop(0);
        }
        Location where = SurvivalBlocks.dropPoint(block);
        Position region = BukkitRefs.toPosition(where);
        scheduler.onRegion(region, () -> pipeline.route(player, where, drops, stages));
    }
}
