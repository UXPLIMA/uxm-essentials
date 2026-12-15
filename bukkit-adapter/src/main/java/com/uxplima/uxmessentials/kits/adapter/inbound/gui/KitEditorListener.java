package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitEditorListener implements Listener {

    private final KitEditorView editorView;

    public KitEditorListener(KitEditorView editorView) {
        this.editorView = Objects.requireNonNull(editorView, "editorView");
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof KitEditorHolder editorHolder) {
            editorView.onClose(editorHolder);
        }
    }
}
