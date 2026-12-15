package com.uxplima.uxmessentials.redis;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmessentials.shared.network.RedisTransportFactory;

final class LettuceRedisTransportFactory implements RedisTransportFactory {

    @Override
    public BusTransport redis(
            String host, int port, String password, int db, String channel, Scheduler scheduler, Logger log) {
        return RedisBusTransports.redis(host, port, password, db, channel, scheduler, log);
    }
}
