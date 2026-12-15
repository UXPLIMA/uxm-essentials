package com.uxplima.uxmessentials.shared.application.hop;

import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HopResolver {

    HopKind kind();

    HopNotices notices();

    String label(PendingHop hop);

    HopResolution resolve(PendingHop hop);

    boolean refund(PlayerRef who, HopCharge charge);

    boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge);

    default void failed(PlayerRef who, String label, HopNotice reason) {}
}
