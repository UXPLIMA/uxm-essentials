package com.uxplima.uxmessentials.redis;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmlib.redis.LettuceRedisBus;
import com.uxplima.uxmlib.redis.RedisBus;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.StaticCredentialsProvider;

public final class RedisBusTransports {

    private RedisBusTransports() {}

    public static BusTransport redis(
            String host, int port, String password, int db, String channel, Scheduler scheduler, Logger log) {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");

        RedisURI.Builder uri = RedisURI.builder().withHost(host).withPort(port);
        if (db != 0) {
            uri.withDatabase(db);
        }
        if (!password.isEmpty()) {
            uri.withAuthentication(new StaticCredentialsProvider(null, password.toCharArray()));
        }
        RedisClient client = RedisClient.create(uri.build());
        RedisBus bus = new LettuceRedisBus(client, log::warn);
        return new RedisBusTransportAdapter(bus, channel, log);
    }
}
