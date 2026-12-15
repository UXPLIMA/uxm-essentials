package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmessentials.shared.network.RedisTransportFactory;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class DeferredRedisTransport implements BusTransport {

    private final Plugin plugin;
    private final NetworkConfig.Redis redis;
    private final Scheduler scheduler;
    private final Logger log;

    private volatile BusTransport delegate = new LocalOnlyBusTransport();

    DeferredRedisTransport(Plugin plugin, NetworkConfig.Redis redis, Scheduler scheduler, Logger log) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.redis = Objects.requireNonNull(redis, "redis");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void start(Consumer<byte[]> onFrame) {
        Objects.requireNonNull(onFrame, "onFrame");
        BusTransport resolved = resolve();
        delegate = resolved;
        resolved.start(onFrame);
    }

    private BusTransport resolve() {
        RedisTransportFactory factory = plugin.getServer().getServicesManager().load(RedisTransportFactory.class);
        if (factory == null) {
            log.warn("network.transport=redis but the uxmEssentials-redis companion plugin is not deployed; "
                    + "redis bus disabled. Drop uxmEssentials-redis.jar in plugins/ to enable the redis transport");
            return new LocalOnlyBusTransport();
        }
        return factory.redis(redis.host(), redis.port(), redis.password(), redis.db(), redis.channel(), scheduler, log);
    }

    @Override
    public void send(byte[] frame) {
        delegate.send(frame);
    }

    @Override
    public void stop() {
        delegate.stop();
    }

    @Override
    public boolean healthy() {
        return delegate.healthy();
    }

    BusTransport delegate() {
        return delegate;
    }
}
