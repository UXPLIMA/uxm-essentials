package com.uxplima.uxmessentials.villagers.adapter.inbound.gui;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerRecipeStore;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VillagerManagerView {

    private final Scheduler scheduler;
    private final PdcVillagerFlags flags;
    private final VillagerRecipeStore recipeStore;
    private final VillagerManagerWindow window;
    private final Set<VillagerManagerHolder> open = ConcurrentHashMap.newKeySet();

    public VillagerManagerView(
            Scheduler scheduler,
            PdcVillagerFlags flags,
            VillagerRecipeStore recipeStore,
            VillagerManagerWindow window) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.recipeStore = Objects.requireNonNull(recipeStore, "recipeStore");
        this.window = Objects.requireNonNull(window, "window");
    }

    public void open(Player player, PlayerRef editor, Villager villager) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(editor, "editor");
        Objects.requireNonNull(villager, "villager");
        scheduler.onEntity(editor, () -> {
            Player live = Bukkit.getPlayer(editor.uuid());
            if (live != null && live.isOnline()) {
                window.open(beginSession(editor, villager));
            }
        });
    }

    public void flushAll() {
        for (VillagerManagerHolder holder : Set.copyOf(open)) {
            if (open.remove(holder)) {
                drain(holder);
            }
        }
    }

    public int openCount() {
        return open.size();
    }

    VillagerManagerHolder beginSession(PlayerRef editor, Villager villager) {
        VillagerManagerHolder holder = new VillagerManagerHolder(
                editor, villager, villager.getRecipes(), BukkitRefs.toPosition(villager.getLocation()));
        open.add(holder);
        return holder;
    }

    String villagerLabel(VillagerManagerHolder holder) {
        return holder.villager().getProfession().key().value();
    }

    boolean tradingDisabled(VillagerManagerHolder holder) {
        return flags.tradesDisabled(holder.villager());
    }

    void toggleTrading(VillagerManagerHolder holder) {
        Villager villager = holder.villager();
        flags.setTradesDisabled(villager, !flags.tradesDisabled(villager));
        window.redraw(holder.editor());
    }

    void removeTrade(VillagerManagerHolder holder, int index) {
        window.live(holder.editor()).ifPresent(inv -> window.clearTrade(inv, index));
    }

    List<@Nullable ItemStack> currentTrades(VillagerManagerHolder holder, int trades) {
        return VillagerManagerLayout.paint(holder.originalRecipes(), trades);
    }

    void onWindowClosed(VillagerManagerHolder holder, List<@Nullable ItemStack> contents) {
        Objects.requireNonNull(holder, "holder");
        if (open.remove(holder)) {
            persist(holder, contents);
        }
    }

    private void drain(VillagerManagerHolder holder) {
        scheduler.onEntity(
                holder.editor(),
                () -> window.live(holder.editor()).ifPresent(inv -> persist(holder, Arrays.asList(window.read(inv)))));
    }

    private void persist(VillagerManagerHolder holder, List<@Nullable ItemStack> contents) {
        List<MerchantRecipe> recipes = VillagerManagerLayout.readRecipes(contents, holder.originalRecipes());
        Villager villager = holder.villager();
        scheduler.onRegion(holder.villagerPosition(), () -> {
            villager.setRecipes(recipes);
            recipeStore.store(villager, recipes);
        });
    }
}
