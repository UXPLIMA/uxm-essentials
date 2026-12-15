package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import com.uxplima.uxmessentials.shared.network.NetworkMessage;

@FunctionalInterface
public interface RemoteSyncListener {

    void onRemoteChange(NetworkMessage message);
}
