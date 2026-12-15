package com.uxplima.uxmessentials.vanish.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import com.uxplima.uxmessentials.shared.network.VanishStateChanged;
import com.uxplima.uxmessentials.vanish.application.VanishSync;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus.PeerRun;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BusVanishBus implements VanishBus {

    private final BusPublisher publisher;
    private final long bootNonce;
    private final boolean enabled;
    private final Map<String, Long> bootByPeer = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private volatile @Nullable Listener listener;

    public BusVanishBus(BusPublisher publisher, long bootNonce, boolean enabled) {
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.bootNonce = bootNonce;
        this.enabled = enabled;
    }

    @Override
    public void publish(VanishSync change) {
        Objects.requireNonNull(change, "change");
        publisher.publish(new VanishStateChanged(
                publisher.serverId(),
                change.player(),
                change.playerName(),
                change.vanished(),
                change.level().level(),
                false,
                bootNonce,
                sequence.incrementAndGet()));
    }

    @Override
    public void publishDeparture(PlayerRef who, VanishLevel level) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(level, "level");
        publisher.publish(new VanishStateChanged(
                publisher.serverId(),
                who.uuid(),
                who.name(),
                true,
                level.level(),
                true,
                bootNonce,
                sequence.incrementAndGet()));
    }

    @Override
    public void subscribe(Listener listener) {
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    @Override
    public boolean healthy() {
        return enabled;
    }

    private static long runOf(long nonce) {
        return nonce == ServerPing.NO_NONCE ? NetworkVanishStore.UNKNOWN_RUN : nonce;
    }

    public void onFrame(NetworkMessage message) {
        Listener target = listener;
        if (target == null) {
            return;
        }
        switch (message) {
            case VanishStateChanged frame
            when frame.departed() ->
                target.departed(frame.originServer(), runOf(frame.run()), frame.sequence(), frame.player());
            case VanishStateChanged frame ->
                target.changed(
                        frame.originServer(),
                        runOf(frame.run()),
                        frame.sequence(),
                        new VanishSync(
                                frame.player(), frame.playerName(), frame.vanished(), VanishLevel.of(frame.level())));
            case ServerPing ping -> {
                Long previous = bootByPeer.put(ping.originServer(), ping.bootNonce());
                PeerRun run;
                if (previous == null) {
                    run = PeerRun.FIRST_HEARD;
                } else if (previous == ping.bootNonce()) {
                    run = PeerRun.SAME_RUN;
                } else {
                    run = PeerRun.NEW_RUN;
                }
                target.pinged(ping.originServer(), runOf(ping.bootNonce()), run);
            }
            default -> {}
        }
    }
}
