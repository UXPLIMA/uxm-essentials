package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Objects;
import java.util.Set;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.survival.adapter.outbound.PdcSurvivalToggles;
import com.uxplima.uxmessentials.survival.application.SurvivalConfig.Veinminer;
import com.uxplima.uxmessentials.survival.domain.ConnectedBlockSearch;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VeinminerListener implements Listener {

    private static final String PERMISSION = ContentPermissions.SURVIVAL_VEINMINER;

    private final Veinminer config;
    private final Set<Material> triggers;
    private final PdcSurvivalToggles toggles;
    private final @Nullable AutoDropsPipeline autoDrops;
    private final ConnectedBlockSearch search;

    public VeinminerListener(Veinminer config, Set<Material> triggers, PdcSurvivalToggles toggles) {
        this(config, triggers, toggles, null);
    }

    public VeinminerListener(
            Veinminer config,
            Set<Material> triggers,
            PdcSurvivalToggles toggles,
            @Nullable AutoDropsPipeline autoDrops) {
        this.config = Objects.requireNonNull(config, "config");
        this.triggers = Set.copyOf(Objects.requireNonNull(triggers, "triggers"));
        this.toggles = Objects.requireNonNull(toggles, "toggles");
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
        if (!triggers.contains(origin.getType())) {
            return;
        }
        if (applies(player)) {
            vein(origin, player);
        }
    }

    private boolean applies(Player player) {
        return player.hasPermission(PERMISSION)
                && toggles.veinminerActive(player, true)
                && (!config.sneakRequired() || player.isSneaking());
    }

    private void vein(Block origin, Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        int broken = SurvivalBlocks.breakConnected(search, origin, tool, cascadeSink(player));
        if (broken == 0) {
            return;
        }
        if (config.toolDurability()) {
            SurvivalBlocks.drainMainHand(player, broken);
        }
        SurvivalBlocks.addExhaustion(player, config.hungerCost(), broken);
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
}
