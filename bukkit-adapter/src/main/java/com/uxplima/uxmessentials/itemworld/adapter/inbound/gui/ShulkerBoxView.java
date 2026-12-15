package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.itemworld.domain.ItemworldMessageKey;
import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowShown;
import com.uxplima.uxmessentials.shared.adapter.outbound.style.StyledText;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ShulkerBoxView {

    static final int SIZE = 27;

    private final Messages messages;
    private final Scheduler scheduler;
    private final Map<UUID, ShulkerBoxHolder> open = new ConcurrentHashMap<>();

    public ShulkerBoxView(Messages messages, Scheduler scheduler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void open(Player player, PlayerRef owner) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(owner, "owner");
        if (open.containsKey(owner.uuid())) {
            return;
        }
        int slot = player.getInventory().getHeldItemSlot();
        ItemStack source = player.getInventory().getItem(slot);
        ShulkerBox box = shulkerStateOf(source);
        if (box == null) {
            return;
        }
        ShulkerBoxHolder holder = new ShulkerBoxHolder(owner, slot);
        Inventory view = Bukkit.createInventory(holder, SIZE, title(player));
        holder.attach(view);
        view.setContents(box.getInventory().getContents());
        open.put(owner.uuid(), holder);
        player.openInventory(view);
        if (!WindowShown.showing(player, view)) {
            open.remove(owner.uuid(), holder);
        }
    }

    void onClose(ShulkerBoxHolder holder, Player closer) {
        Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(closer, "closer");
        if (open.remove(holder.owner().uuid(), holder)) {
            writeBack(closer, holder);
        }
    }

    public void onQuit(Player player) {
        Objects.requireNonNull(player, "player");
        ShulkerBoxHolder holder = open.remove(player.getUniqueId());
        if (holder != null) {
            writeBack(player, holder);
        }
    }

    public void flushAll() {
        for (ShulkerBoxHolder holder : Map.copyOf(open).values()) {
            if (open.remove(holder.owner().uuid(), holder)) {
                scheduler.onEntity(holder.owner(), () -> {
                    Player live = Bukkit.getPlayer(holder.owner().uuid());
                    if (live != null) {
                        writeBack(live, holder);
                    }
                });
            }
        }
    }

    public int openCount() {
        return open.size();
    }

    private void writeBack(Player player, ShulkerBoxHolder holder) {
        ItemStack source = player.getInventory().getItem(holder.sourceSlot());
        if (source == null
                || !(source.getItemMeta() instanceof BlockStateMeta meta)
                || !(meta.getBlockState() instanceof ShulkerBox box)) {
            return;
        }
        box.getInventory().setContents(holder.getInventory().getContents());
        meta.setBlockState(box);
        source.setItemMeta(meta);
        player.getInventory().setItem(holder.sourceSlot(), source);
    }

    private Component title(Player player) {
        PlayerRef ref = new PlayerRef(player.getUniqueId(), player.getName());
        return StyledText.title(messages.resolve(ref, ItemworldMessageKey.SHULKER_TITLE, Map.of()));
    }

    private static @Nullable ShulkerBox shulkerStateOf(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir() || !(item.getItemMeta() instanceof BlockStateMeta meta)) {
            return null;
        }
        return meta.getBlockState() instanceof ShulkerBox box ? box : null;
    }
}
