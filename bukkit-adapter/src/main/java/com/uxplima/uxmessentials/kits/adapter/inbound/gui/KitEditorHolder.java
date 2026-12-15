package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class KitEditorHolder implements InventoryHolder {

    private final PlayerRef editor;
    private final KitDefinition kit;
    private @Nullable Inventory inventory;

    KitEditorHolder(PlayerRef editor, KitDefinition kit) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.kit = Objects.requireNonNull(kit, "kit");
    }

    PlayerRef editor() {
        return editor;
    }

    KitDefinition kit() {
        return kit;
    }

    void attach(Inventory built) {
        this.inventory = Objects.requireNonNull(built, "built");
    }

    @Override
    public Inventory getInventory() {
        Inventory built = inventory;
        if (built == null) {
            throw new IllegalStateException("kit editor inventory not attached yet");
        }
        return built;
    }
}
