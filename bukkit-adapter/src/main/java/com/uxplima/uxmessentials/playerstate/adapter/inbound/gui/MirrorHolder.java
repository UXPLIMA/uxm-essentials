package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class MirrorHolder {

    private final MirrorEdits.Edit<ItemStack> edit;
    private final Consumer<@Nullable ItemStack[]> writeBack;

    MirrorHolder(MirrorEdits.Edit<ItemStack> edit, Consumer<@Nullable ItemStack[]> writeBack) {
        this.edit = Objects.requireNonNull(edit, "edit");
        this.writeBack = Objects.requireNonNull(writeBack, "writeBack");
    }

    PlayerRef viewer() {
        return edit.viewer();
    }

    PlayerRef target() {
        return edit.target();
    }

    MirrorEdits.Edit<ItemStack> edit() {
        return edit;
    }

    boolean editable() {
        return edit.accepting();
    }

    MirrorKind kind() {
        return edit.kind();
    }

    @Nullable ItemStack[] snapshot() {
        return edit.base().toArray(new ItemStack[0]);
    }

    void writeBack(@Nullable ItemStack[] contents) {
        writeBack.accept(contents);
    }
}
