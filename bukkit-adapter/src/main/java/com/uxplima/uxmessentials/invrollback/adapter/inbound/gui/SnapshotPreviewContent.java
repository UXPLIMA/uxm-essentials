package com.uxplima.uxmessentials.invrollback.adapter.inbound.gui;

import java.util.List;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.invrollback.adapter.outbound.InventorySnapshotCodec;
import com.uxplima.uxmlib.menu.providers.ContentProvider;
import com.uxplima.uxmlib.menu.providers.ContentRegions;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.ContentRegionSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class SnapshotPreviewContent implements ContentProvider {

    @Override
    public List<@Nullable ItemStack> render(MenuContext ctx, ContentRegionSpec region) {
        SnapshotPreview preview = ctx.subject(SnapshotPreview.class);
        InventorySnapshotCodec.Decoded decoded =
                InventorySnapshotCodec.decode(preview.snapshot().contents());
        return ContentRegions.copies(decoded.contents(), SnapshotPreviewWindow.SNAPSHOT_SLOTS);
    }
}
