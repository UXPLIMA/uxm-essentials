package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.EnderseeView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.InvseeView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.OfflineContainerView;
import com.uxplima.uxmessentials.playerstate.application.port.InventoryViewer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitInventoryViewer implements InventoryViewer {

    private final InvseeView invseeView;
    private final EnderseeView enderseeView;
    private final OfflineContainerView offlineView;

    public BukkitInventoryViewer(InvseeView invseeView, EnderseeView enderseeView, OfflineContainerView offlineView) {
        this.invseeView = Objects.requireNonNull(invseeView, "invseeView");
        this.enderseeView = Objects.requireNonNull(enderseeView, "enderseeView");
        this.offlineView = Objects.requireNonNull(offlineView, "offlineView");
    }

    @Override
    public void viewInventory(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(shown, "shown");
        if (isOnline(subject)) {
            invseeView.open(viewer, subject, shown);
        } else {
            offlineView.openInventory(viewer, subject, shown);
        }
    }

    @Override
    public void viewEnderChest(PlayerRef viewer, PlayerRef subject, Runnable shown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(shown, "shown");
        if (isOnline(subject)) {
            enderseeView.open(viewer, subject, shown);
        } else {
            offlineView.openEnderChest(viewer, subject, shown);
        }
    }

    private static boolean isOnline(PlayerRef subject) {
        Player target = Bukkit.getPlayer(subject.uuid());
        return target != null && target.isOnline();
    }
}
