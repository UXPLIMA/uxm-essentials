package com.uxplima.uxmessentials.economy.application.port;

import java.util.Map;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SellerInventory {

    boolean giveBack(PlayerRef seller, Map<String, Integer> items);
}
