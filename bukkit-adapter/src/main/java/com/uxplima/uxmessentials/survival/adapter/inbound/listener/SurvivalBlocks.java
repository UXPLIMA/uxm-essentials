package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import com.uxplima.uxmessentials.survival.domain.BlockPos;
import com.uxplima.uxmessentials.survival.domain.ConnectedBlockSearch;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class SurvivalBlocks {

    private SurvivalBlocks() {}

    static Location dropPoint(Block block) {
        return block.getLocation().toCenterLocation();
    }

    static boolean hasBlockEntity(Block block) {
        return block.getState(false) instanceof TileState;
    }

    static int breakConnected(ConnectedBlockSearch search, Block origin, ItemStack tool) {
        return breakConnected(search, origin, tool, null);
    }

    static int breakConnected(ConnectedBlockSearch search, Block origin, ItemStack tool, @Nullable CascadeSink sink) {
        return breakGroup(origin, connectedGroup(search, origin), tool, sink);
    }

    static List<BlockPos> connectedGroup(ConnectedBlockSearch search, Block origin) {
        Material type = origin.getType();
        World world = origin.getWorld();
        BlockPos start = new BlockPos(origin.getX(), origin.getY(), origin.getZ());
        return search.from(
                start, pos -> world.getBlockAt(pos.x(), pos.y(), pos.z()).getType() == type);
    }

    static int breakGroup(Block origin, List<BlockPos> group, ItemStack tool, @Nullable CascadeSink sink) {
        World world = origin.getWorld();
        BlockPos start = new BlockPos(origin.getX(), origin.getY(), origin.getZ());
        int broken = 0;
        for (BlockPos pos : group) {
            if (pos.equals(start)) {
                continue;
            }
            Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
            if (sink == null || hasBlockEntity(block)) {
                block.breakNaturally(tool);
            } else {
                List<ItemStack> drops = new ArrayList<>(block.getDrops(tool));
                Location where = dropPoint(block);
                block.setType(Material.AIR);
                sink.accept(where, drops);
            }
            broken++;
        }
        return broken;
    }

    @FunctionalInterface
    interface CascadeSink {
        void accept(Location where, List<ItemStack> drops);
    }

    static void drainMainHand(Player player, int damage) {
        if (damage <= 0) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        int max = tool.getType().getMaxDurability();
        if (max <= 0 || !(tool.getItemMeta() instanceof Damageable meta)) {
            return;
        }
        int worn = meta.getDamage() + damage;
        if (worn >= max) {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            return;
        }
        meta.setDamage(worn);
        tool.setItemMeta((ItemMeta) meta);
        player.getInventory().setItemInMainHand(tool);
    }

    static void addExhaustion(Player player, double perBlock, int blocks) {
        if (perBlock <= 0 || blocks <= 0) {
            return;
        }
        player.setExhaustion(player.getExhaustion() + (float) (perBlock * blocks));
    }

    static boolean isAxe(Material material) {
        return material.name().endsWith("_AXE");
    }
}
