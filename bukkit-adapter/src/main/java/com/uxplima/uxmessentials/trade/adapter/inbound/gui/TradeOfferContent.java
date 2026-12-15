package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.providers.ContentClick;
import com.uxplima.uxmlib.menu.providers.ContentProvider;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ContentRegionSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class TradeOfferContent implements ContentProvider {

    private final TradeView view;

    private final Set<Material> blacklist;

    TradeOfferContent(TradeView view, List<Material> blacklist) {
        this.view = Objects.requireNonNull(view, "view");
        this.blacklist = blacklist.isEmpty() ? Set.of() : EnumSet.copyOf(blacklist);
    }

    @Override
    public List<@Nullable ItemStack> render(MenuContext ctx, ContentRegionSpec region) {
        return view.ownOffer(TradeWindow.holder(ctx));
    }

    @Override
    public boolean repaintsOnRedraw() {
        return false;
    }

    @Override
    public boolean allows(MenuContext ctx, ContentRegionSpec region, ContentClick click) {
        TradeHolder holder = TradeWindow.holder(ctx);
        if (!view.acceptsItems(holder)) {
            return false;
        }
        if (click.inserted().filter(this::isBlacklisted).isPresent()) {
            view.refuseBlacklisted(holder);
            return false;
        }
        view.scheduleSync(holder);
        return true;
    }

    @Override
    public void readBack(MenuContext ctx, ContentRegionSpec region, List<@Nullable ItemStack> contents) {
        view.onWindowClosed(TradeWindow.holder(ctx), contents);
    }

    private boolean isBlacklisted(ItemStack stack) {
        return blacklist.contains(stack.getType());
    }
}
