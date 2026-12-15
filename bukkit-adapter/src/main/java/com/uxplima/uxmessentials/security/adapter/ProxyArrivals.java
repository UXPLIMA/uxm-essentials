package com.uxplima.uxmessentials.security.adapter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.security.application.SessionCarry;
import com.uxplima.uxmessentials.security.application.SessionCarry.Arrival;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.CarrierReceipts;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.RemoteSyncListener;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.ProxyConnectionFrame;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ProxyArrivals implements RemoteSyncListener {

    static final Duration WAIT = Duration.ofSeconds(3);

    private final Scheduler scheduler;
    private final CarrierReceipts receipts;
    private final String serverId;
    private final BooleanSupplier proxyAnswering;
    private final SessionCarry carry;
    private final Logger log;
    private final Clock clock;

    private final Map<UUID, Long> joins = new ConcurrentHashMap<>();

    private final Map<UUID, Heard> heard = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<Arrival>> waiting = new ConcurrentHashMap<>();
    private final AtomicBoolean warnedServerName = new AtomicBoolean();

    public ProxyArrivals(
            Scheduler scheduler,
            CarrierReceipts receipts,
            String serverId,
            BooleanSupplier proxyAnswering,
            SessionCarry carry,
            Logger log,
            Clock clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        this.proxyAnswering = Objects.requireNonNull(proxyAnswering, "proxyAnswering");
        this.carry = Objects.requireNonNull(carry, "carry");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void joined(UUID player) {
        Objects.requireNonNull(player, "player");
        joins.put(player, receipts.now());
        heard.remove(player);
    }

    @Override
    public void onRemoteChange(NetworkMessage message) {
        if (!(message instanceof ProxyConnectionFrame frame)
                || !frame.originServer().equals(ProxyConnectionFrame.PROXY)) {
            return;
        }
        Optional<CarrierReceipts.Receipt> receipt = receipts.take(frame.frameId());
        if (receipt.isEmpty() || !receipt.get().carrier().equals(frame.player())) {
            return;
        }
        if (!frame.server().equals(serverId)) {
            if (warnedServerName.compareAndSet(false, true)) {
                log.warn(
                        "event=security_proxy_server_mismatch proxy_name={} server_name={} the proxy calls this backend"
                                + " by another name than network.server-name, so no switch it confirms is carried here",
                        frame.server(),
                        serverId);
            }
            return;
        }
        remember();
        Heard word = new Heard(frame, receipt.get().receivedNanos());
        heard.merge(frame.player(), word, (old, now) -> now.receivedNanos() - old.receivedNanos() >= 0 ? now : old);
        CompletableFuture<Arrival> asked = waiting.get(frame.player());
        if (asked != null && current(frame.player(), word) && waiting.remove(frame.player(), asked)) {
            asked.complete(arrival(frame));
        }
    }

    public CompletableFuture<Arrival> arrival(UUID player) {
        Objects.requireNonNull(player, "player");
        if (!proxyAnswering.getAsBoolean() && !proxySeen()) {
            return CompletableFuture.completedFuture(new Arrival.NoProxy());
        }
        Optional<ProxyConnectionFrame> known = said(player);
        if (known.isPresent()) {
            return CompletableFuture.completedFuture(arrival(known.get()));
        }
        CompletableFuture<Arrival> answer = new CompletableFuture<>();
        waiting.put(player, answer);
        Optional<ProxyConnectionFrame> late = said(player);
        if (late.isPresent() && waiting.remove(player, answer)) {
            answer.complete(arrival(late.get()));
            return answer;
        }
        try {
            scheduler.asyncAfter(WAIT, () -> {
                if (waiting.remove(player, answer)) {
                    answer.complete(new Arrival.Unconfirmed());
                }
            });
        } catch (RuntimeException refused) {
            waiting.remove(player, answer);
            answer.complete(new Arrival.Unconfirmed());
        }
        return answer;
    }

    public Optional<UUID> connection(UUID player) {
        return said(Objects.requireNonNull(player, "player")).map(ProxyConnectionFrame::connection);
    }

    public void left(UUID player) {
        Objects.requireNonNull(player, "player");
        joins.remove(player);
        heard.remove(player);
    }

    private Optional<ProxyConnectionFrame> said(UUID player) {
        Heard word = heard.get(player);
        return word != null && current(player, word) ? Optional.of(word.frame()) : Optional.empty();
    }

    private boolean current(UUID player, Heard word) {
        Long began = joins.get(player);
        return began != null && word.receivedNanos() - began >= 0;
    }

    private boolean proxySeen() {
        try {
            return carry.proxySeen();
        } catch (RuntimeException failure) {
            log.error("event=security_proxy_seen_unread", failure);
            return true;
        }
    }

    private void remember() {
        Instant now = clock.instant();
        try {
            scheduler.async(() -> {
                try {
                    carry.proxyHeard(now);
                } catch (RuntimeException failure) {
                    log.error("event=security_proxy_seen_unwritten", failure);
                }
            });
        } catch (RuntimeException refused) {
            // ignored
        }
    }

    private static Arrival arrival(ProxyConnectionFrame frame) {
        return frame.switched() ? new Arrival.ProxySwitch(frame.connection()) : new Arrival.ProxyLogin();
    }

    private record Heard(ProxyConnectionFrame frame, long receivedNanos) {}
}
