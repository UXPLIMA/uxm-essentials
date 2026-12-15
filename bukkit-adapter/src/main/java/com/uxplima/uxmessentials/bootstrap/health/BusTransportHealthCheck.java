package com.uxplima.uxmessentials.bootstrap.health;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusHealth;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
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
            return HealthResult.ok("disabled (network.enabled = false); running local-only");
        }
        long now = clock.getAsLong();
        List<String> parts = new ArrayList<>();
        boolean proxyWorking = true;
        boolean proxyIdle = false;
        boolean proxyRefusing = false;
        if (bus.proxy().isPresent()) {
            BusHealth.ProxyLink link = bus.proxy().get();
            proxyWorking = link.answeredWithin(now, bus.answerWindow());
            proxyIdle = !proxyWorking && link.registered() && link.waitingForPlayer();
            proxyRefusing = link.refusedWithin(now, bus.answerWindow());
            parts.add(proxyLine(link, now));
            if (proxyRefusing) {
                parts.add(refusedLine(link, now));
            }
        }
        boolean redisWorking = true;
        if (bus.redisConnected().isPresent()) {
            redisWorking = bus.redisConnected().get();
            parts.add(
                    redisWorking
                            ? "redis connected"
                            : "redis DISCONNECTED. Check network.redis and that uxmEssentials-redis is in plugins/");
        }
        boolean redisCarries = bus.redisConnected().isPresent() && redisWorking;
        boolean working = (proxyWorking || (proxyIdle && redisCarries)) && redisWorking && !proxyRefusing;
        String message = "enabled, transport=" + bus.transport() + ", " + String.join("; ", parts);
        return working ? HealthResult.ok(message) : HealthResult.warn(message);
    }

    private String proxyLine(BusHealth.ProxyLink link, long now) {
        if (!link.signing()) {
            return "proxy OFF: network.bus.secret is not set, shorter than " + BusSecret.MIN_LENGTH
                    + " characters, the documentation's example or too easy to guess, so no frame is sent or accepted"
                    + " through the proxy. Put the same random secret on every backend and restart";
        }
        if (!link.registered()) {
            return "proxy channel not registered yet (the bus starts on the first tick)";
        }
        if (link.answeredWithin(now, bus.answerWindow())) {
            return "proxy connected, last answer " + secondsSince(link, now) + "s ago";
        }
        if (link.waitingForPlayer()) {
            return "proxy idle: no player online on this backend to carry frames, so the proxy cannot answer until one"
                    + " joins";
        }
        if (link.lastAnswerMillis().isEmpty()) {
            return "proxy NOT ANSWERING: no frame has come back through the proxy. Install uxmEssentials-velocity on"
                    + " the Velocity proxy, or update it to the same release as this plugin (an older proxy jar does"
                    + " not answer). BungeeCord does not relay the bus; use Redis there";
        }
        return "proxy NOT ANSWERING for " + secondsSince(link, now) + "s. Check that uxmEssentials-velocity is on the"
                + " proxy and on the same release as this plugin";
    }

    private static String refusedLine(BusHealth.ProxyLink link, long now) {
        long ago = Duration.ofMillis(Math.max(0, now - link.lastRefusedMillis().orElse(now)))
                .toSeconds();
        return "proxy REFUSED " + link.refusedFrames() + " frame(s), last " + ago + "s ago: not signed with this"
                + " server's network.bus.secret, or signed too far from its clock. Give every backend the same secret"
                + " and release and keep their clocks in time; a player's client sending forged frames shows the same"
                + " way";
    }

    private static long secondsSince(BusHealth.ProxyLink link, long now) {
        return Duration.ofMillis(Math.max(0, now - link.lastAnswerMillis().orElse(now)))
                .toSeconds();
    }
}
