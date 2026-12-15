package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import com.uxplima.uxmessentials.shared.network.NetworkMessage;

public interface BusPublisher {

    void publish(NetworkMessage message);

    String serverId();
}
