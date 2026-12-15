package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PickPlayerTile {

    private PickPlayerTile() {}

    public static BiConsumer<Player, PlayerRef> opener(
            PlayerPickerView picker, MessageKey title, PlayerLookup lookup, HubTrail trail, PickedPanel panel) {
        Objects.requireNonNull(picker, "picker");
        Objects.requireNonNull(trail, "trail");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(lookup, "lookup");
        Objects.requireNonNull(panel, "panel");
        return (player, viewer) -> picker.open(
                player,
                viewer,
                new PlayerPickerView.Request(
                                title,
                                target -> panel.open(player, viewer, target),
                                lookup::matchByName,
                                SharedMessageKey.COMMAND_UNKNOWN_PLAYER)
                        .fromHub(trail::back));
    }

    @FunctionalInterface
    public interface PickedPanel {

        void open(Player player, PlayerRef viewer, PlayerRef target);
    }
}
