package com.uxplima.uxmessentials.shared.adapter.inbound.ip;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.RelayAddresses;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.application.port.IpTokens;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class IpHistoryRecorder implements Listener {

    private final IpHistoryStore store;
    private final IpTokens tokens;
    private final Scheduler scheduler;
    private final Clock clock;
    private final boolean retainAddress;
    private final RelayAddresses relays;
    private final List<IpHistoryObserver> observers = new CopyOnWriteArrayList<>();

    public IpHistoryRecorder(
            IpHistoryStore store,
            IpTokens tokens,
            Scheduler scheduler,
            Clock clock,
            boolean retainAddress,
            RelayAddresses relays) {
        this.store = Objects.requireNonNull(store, "store");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.retainAddress = retainAddress;
        this.relays = Objects.requireNonNull(relays, "relays");
    }

    public void observe(IpHistoryObserver observer) {
        observers.add(Objects.requireNonNull(observer, "observer"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String address = addressOf(player);
        if (address == null || relays.isRelay(address)) {
            return;
        }
        PlayerRef who = BukkitRefs.toRef(player);
        scheduler.async(() -> record(who, address));
    }

    private void record(PlayerRef who, String address) {
        String token = tokens.tokenFor(address);
        store.record(who.uuid(), token, retainAddress ? address : null, clock.instant());
        observers.forEach(observer -> observer.onRecorded(who, token));
    }

    private static @Nullable String addressOf(Player player) {
        InetSocketAddress socket = player.getAddress();
        if (socket == null) {
            return null;
        }
        InetAddress address = socket.getAddress();
        return address == null ? null : address.getHostAddress();
    }
}
