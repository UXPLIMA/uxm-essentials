package com.uxplima.uxmessentials.security.adapter.inbound.gui;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface KeypadActions {

    void submit(Player player, PlayerRef viewer, String candidate);

    void requestTotp(Player player, PlayerRef viewer);
}
