package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ManagementGuiEntry(
        String id, MessageKey label, Material icon, String permission, BiConsumer<Player, PlayerRef> opener) {

    public ManagementGuiEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(opener, "opener");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must be non-blank");
        }
        if (permission.isBlank()) {
            throw new IllegalArgumentException("permission must be non-blank");
        }
    }

    public void open(Player player, PlayerRef viewer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(viewer, "viewer");
        opener.accept(player, viewer);
    }
}
