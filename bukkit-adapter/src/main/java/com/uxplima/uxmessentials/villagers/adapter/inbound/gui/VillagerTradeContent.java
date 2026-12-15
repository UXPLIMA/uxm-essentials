package com.uxplima.uxmessentials.villagers.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.providers.ContentClick;
import com.uxplima.uxmlib.menu.providers.ContentProvider;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ContentRegionSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class VillagerTradeContent implements ContentProvider {

    private final VillagerManagerView view;
    private final int trades;

    VillagerTradeContent(VillagerManagerView view, int trades) {
        this.view = Objects.requireNonNull(view, "view");
        this.trades = trades;
    }

    @Override
    public List<@Nullable ItemStack> render(MenuContext ctx, ContentRegionSpec region) {
        return view.currentTrades(ctx.subject(VillagerManagerHolder.class), trades);
    }

    @Override
    public boolean repaintsOnRedraw() {
        return false;
    }

    @Override
    public boolean allows(MenuContext ctx, ContentRegionSpec region, ContentClick click) {
        return true;
    }

    @Override
    public void readBack(MenuContext ctx, ContentRegionSpec region, List<@Nullable ItemStack> contents) {
        view.onWindowClosed(ctx.subject(VillagerManagerHolder.class), contents);
    }
}
