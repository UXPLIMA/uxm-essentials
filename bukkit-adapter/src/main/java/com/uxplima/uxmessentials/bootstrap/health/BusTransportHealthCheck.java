package com.uxplima.uxmessentials.bootstrap.health;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusHealth;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.network.BusSecret;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BusTransportHealthCheck implements HealthCheck {

    private final BusHealth bus;
    private final LongSupplier clock;

    public BusTransportHealthCheck(BusHealth bus) {
        this(bus, System::currentTimeMillis);
    }

    BusTransportHealthCheck(BusHealth bus, LongSupplier clock) {
        this.bus = Objects.requireNonNull(bus, "bus");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return "cross-server-bus";
    }

    @Override
    public HealthResult check() {
        if (!bus.enabled()) {
            return HealthResult.ok(DoctorMessageKey.BUS_OFF);
        }
        long now = clock.getAsLong();
        List<MessageLine> lines = new ArrayList<>();
        lines.add(MessageLine.of(DoctorMessageKey.BUS_ON, "transport", bus.transport()));
        boolean proxyWorking = true;
        boolean proxyIdle = false;
        boolean proxyRefusing = false;
        if (bus.proxy().isPresent()) {
            BusHealth.ProxyLink link = bus.proxy().get();
            proxyWorking = link.answeredWithin(now, bus.answerWindow());
            proxyIdle = !proxyWorking && link.registered() && link.waitingForPlayer();
            proxyRefusing = link.refusedWithin(now, bus.answerWindow());
            lines.add(proxyLine(link, now));
            if (proxyRefusing) {
                lines.add(refusedLine(link, now));
            }
        }
        boolean redisWorking = true;
        if (bus.redisConnected().isPresent()) {
            redisWorking = bus.redisConnected().get();
            lines.add(MessageLine.of(redisWorking ? DoctorMessageKey.BUS_REDIS_UP : DoctorMessageKey.BUS_REDIS_DOWN));
        }
        boolean redisCarries = bus.redisConnected().isPresent() && redisWorking;
        boolean working = (proxyWorking || (proxyIdle && redisCarries)) && redisWorking && !proxyRefusing;
        return new HealthResult(working ? HealthStatus.OK : HealthStatus.WARN, lines);
    }

    private MessageLine proxyLine(BusHealth.ProxyLink link, long now) {
        if (!link.signing()) {
            return MessageLine.of(DoctorMessageKey.BUS_PROXY_OFF, "length", BusSecret.MIN_LENGTH);
        }
        if (!link.registered()) {
            return MessageLine.of(DoctorMessageKey.BUS_PROXY_STARTING);
        }
        if (link.answeredWithin(now, bus.answerWindow())) {
            return MessageLine.of(DoctorMessageKey.BUS_PROXY_CONNECTED, "seconds", secondsSince(link, now));
        }
        if (link.waitingForPlayer()) {
            return MessageLine.of(DoctorMessageKey.BUS_PROXY_IDLE);
        }
        if (link.lastAnswerMillis().isEmpty()) {
            return MessageLine.of(DoctorMessageKey.BUS_PROXY_NEVER);
        }
        return MessageLine.of(DoctorMessageKey.BUS_PROXY_SILENT, "seconds", secondsSince(link, now));
    }

    private static MessageLine refusedLine(BusHealth.ProxyLink link, long now) {
        long ago = Duration.ofMillis(Math.max(0, now - link.lastRefusedMillis().orElse(now)))
                .toSeconds();
        return MessageLine.of(DoctorMessageKey.BUS_PROXY_REFUSED, "count", link.refusedFrames(), "seconds", ago);
    }

    private static long secondsSince(BusHealth.ProxyLink link, long now) {
        return Duration.ofMillis(Math.max(0, now - link.lastAnswerMillis().orElse(now)))
                .toSeconds();
    }
}
