package com.uxplima.uxmessentials.playerstate.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface InventoryViewer {

    void viewInventory(PlayerRef viewer, PlayerRef subject, Runnable shown);

    void viewEnderChest(PlayerRef viewer, PlayerRef subject, Runnable shown);
}
