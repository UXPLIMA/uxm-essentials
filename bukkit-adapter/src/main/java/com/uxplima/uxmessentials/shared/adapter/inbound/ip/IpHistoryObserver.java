package com.uxplima.uxmessentials.shared.adapter.inbound.ip;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface IpHistoryObserver {

    void onRecorded(PlayerRef player, String ipToken);
}
