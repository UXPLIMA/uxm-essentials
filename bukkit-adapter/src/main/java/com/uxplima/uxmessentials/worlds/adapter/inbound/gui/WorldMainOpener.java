package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@FunctionalInterface
@NullMarked
public interface WorldMainOpener {

    void open(Player player, PlayerRef viewer, WorldName world);
}
