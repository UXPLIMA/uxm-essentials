package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.survival.adapter.outbound.PdcSurvivalToggles;
import com.uxplima.uxmessentials.survival.application.SurvivalConfig.TreeFeller;
import com.uxplima.uxmessentials.survival.domain.BlockPos;
import com.uxplima.uxmessentials.survival.domain.ConnectedBlockSearch;
import com.uxplima.uxmessentials.survival.domain.NaturalTree;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TreeFellerListener implements Listener {

    private static final String PERMISSION = ContentPermissions.SURVIVAL_TREEFELLER;

    private final TreeFeller config;
    private final PdcSurvivalToggles toggles;
    private final Scheduler scheduler;
    private final @Nullable AutoDropsPipeline autoDrops;
    private final ConnectedBlockSearch search;

    public TreeFellerListener(TreeFeller config, PdcSurvivalToggles toggles, Scheduler scheduler) {
        this(config, toggles, scheduler, null);
    }

    public TreeFellerListener(
            TreeFeller config, PdcSurvivalToggles toggles, Scheduler scheduler, @Nullable AutoDropsPipeline autoDrops) {
        this.config = Objects.requireNonNull(config, "config");
        this.toggles = Objects.requireNonNull(toggles, "toggles");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.autoDrops = autoDrops;
        this.search = new ConnectedBlockSearch(config.maxBlocks());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || !event.isDropItems()) {
            return;
        }
        Block origin = event.getBlock();
        if (!Tag.LOGS.isTagged(origin.getType())) {
            return;
        }
        if (applies(player)) {
            fell(origin, player);
        }
    }

    private boolean applies(Player player) {
        if (!player.hasPermission(PERMISSION) || !toggles.treeFellerActive(player, true)) {
            return false;
        }
        if (config.sneakRequired() && !player.isSneaking()) {
            return false;
        }
        return !config.requireAxe()
                || SurvivalBlocks.isAxe(
                        player.getInventory().getItemInMainHand().getType());
    }

    private void fell(Block origin, Player player) {
        List<BlockPos> logs = SurvivalBlocks.connectedGroup(search, origin);
        if (!isNaturalTree(origin, logs)) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        int broken = SurvivalBlocks.breakGroup(origin, logs, tool, cascadeSink(player));
        if (broken == 0) {
            return;
        }
        if (config.durabilityDrain()) {
            SurvivalBlocks.drainMainHand(player, broken * config.durabilityMultiplier());
        }
        SurvivalBlocks.addExhaustion(player, config.hungerCost(), broken);
        if (config.replantSaplings()) {
            scheduleReplant(origin);
        }
    }

    private boolean isNaturalTree(Block origin, List<BlockPos> logs) {
        World world = origin.getWorld();
        return NaturalTree.hasNaturalLeaf(logs, pos -> isNaturalLeaf(world.getBlockAt(pos.x(), pos.y(), pos.z())));
    }

    private static boolean isNaturalLeaf(Block block) {
        return Tag.LEAVES.isTagged(block.getType())
                && block.getBlockData() instanceof Leaves leaf
                && !leaf.isPersistent();
    }

    private SurvivalBlocks.@Nullable CascadeSink cascadeSink(Player player) {
        if (autoDrops == null) {
            return null;
        }
        AutoDropsPipeline.Stages stages = autoDrops.stagesFor(player);
        if (!stages.anyActive()) {
            return null;
        }
        return (where, drops) -> autoDrops.route(player, where, drops, stages);
    }

    private void scheduleReplant(Block origin) {
        Optional<Material> sapling = Saplings.forLog(origin.getType());
        if (sapling.isEmpty()
                || !Saplings.isSoil(origin.getRelative(BlockFace.DOWN).getType())) {
            return;
        }
        Material replant = sapling.get();
        World world = origin.getWorld();
        int x = origin.getX();
        int y = origin.getY();
        int z = origin.getZ();
        Position base = BukkitRefs.toPosition(origin.getLocation());
        scheduler.onRegion(base, () -> {
            Block block = world.getBlockAt(x, y, z);
            if (block.getType().isAir()) {
                block.setType(replant);
            }
        });
    }
}
