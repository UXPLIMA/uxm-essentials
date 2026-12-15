package com.uxplima.uxmessentials.shared.network;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public interface RedisTransportFactory {

    BusTransport redis(String host, int port, String password, int db, String channel, Scheduler scheduler, Logger log);
}
