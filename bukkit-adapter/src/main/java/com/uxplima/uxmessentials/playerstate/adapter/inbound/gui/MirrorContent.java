package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.List;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.providers.ContentClick;
import com.uxplima.uxmlib.menu.providers.ContentProvider;
import com.uxplima.uxmlib.menu.providers.ContentRegions;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ContentRegionSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class MirrorContent implements ContentProvider {

    @Override
    public List<@Nullable ItemStack> render(MenuContext ctx, ContentRegionSpec region) {
        MirrorHolder holder = holder(ctx);
        return ContentRegions.copies(holder.snapshot(), MirrorWindow.slotCount(holder.kind()));
    }

    @Override
    public boolean repaintsOnRedraw() {
        return false;
    }

    @Override
    public boolean allows(MenuContext ctx, ContentRegionSpec region, ContentClick click) {
        return holder(ctx).editable();
    }

    @Override
    public void readBack(MenuContext ctx, ContentRegionSpec region, List<@Nullable ItemStack> contents) {
        MirrorHolder holder = holder(ctx);
        holder.writeBack(ContentRegions.toArray(contents, MirrorWindow.slotCount(holder.kind())));
    }

    private static MirrorHolder holder(MenuContext ctx) {
        return ctx.subject(MirrorHolder.class);
    }
}
