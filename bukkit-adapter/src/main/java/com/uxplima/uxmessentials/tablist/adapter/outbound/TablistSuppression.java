package com.uxplima.uxmessentials.tablist.adapter.outbound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoUpdates;
import com.uxplima.uxmlib.packet.tablist.TabListPackets;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketListenerRegistry;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TablistSuppression {

    @FunctionalInterface
    public interface ConnectionGate {
        boolean inject(Player viewer);

        default boolean eject(Player viewer) {
            return false;
        }
    }

    @FunctionalInterface
    public interface Rewriter {
        @Nullable Object forceUnlisted(Object packet, Predicate<UUID> suppress);
    }

    private final ConnectionGate gate;
    private final TabListPackets packets;
    private final Supplier<? extends Collection<? extends Player>> viewers;
    private final Logger log;
    private final Rewriter rewriter;

    private final Map<UUID, Set<UUID>> fillerIds = new ConcurrentHashMap<>();

    private final Set<UUID> active = ConcurrentHashMap.newKeySet();

    public TablistSuppression(
            ConnectionGate gate,
            PacketListenerRegistry registry,
            TabListPackets packets,
            Supplier<? extends Collection<? extends Player>> viewers,
            Logger log) {
        this(gate, registry, packets, viewers, log, PlayerInfoUpdates::forceUnlisted);
    }

    TablistSuppression(
            ConnectionGate gate,
            PacketListenerRegistry registry,
            TabListPackets packets,
            Supplier<? extends Collection<? extends Player>> viewers,
            Logger log,
            Rewriter rewriter) {
        this.gate = Objects.requireNonNull(gate, "gate");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.log = Objects.requireNonNull(log, "log");
        this.rewriter = Objects.requireNonNull(rewriter, "rewriter");
        Objects.requireNonNull(registry, "registry").register(new SuppressListener());
    }

    public void apply(Player viewer, boolean suppress, Set<UUID> plannedFillerIds) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(plannedFillerIds, "plannedFillerIds");
        UUID viewerId = viewer.getUniqueId();
        if (!suppress) {
            disable(viewer);
            return;
        }
        Set<UUID> kept = Set.copyOf(plannedFillerIds);
        Set<UUID> previous = fillerIds.put(viewerId, kept);
        if (active.add(viewerId)) {
            gate.inject(viewer);
            hideReal(viewer, kept);
            return;
        }
        if (previous != null && !previous.equals(kept)) {
            relistChanged(viewer, previous, kept);
        }
    }

    public void disable(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        UUID viewerId = viewer.getUniqueId();
        if (!active.remove(viewerId)) {
            fillerIds.remove(viewerId);
            return;
        }
        fillerIds.remove(viewerId);
        gate.eject(viewer);
        relistReal(viewer, true);
    }

    public void forget(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        UUID viewerId = viewer.getUniqueId();
        boolean wasActive = active.remove(viewerId);
        fillerIds.remove(viewerId);
        if (wasActive) {
            gate.eject(viewer);
        }
    }

    private void relistReal(Player viewer, boolean listed) {
        List<UUID> realIds = realPlayerIds();
        if (!realIds.isEmpty()) {
            packets.send(viewer, packets.relist(realIds, listed));
        }
    }

    private void hideReal(Player viewer, Set<UUID> kept) {
        List<UUID> hidden = new ArrayList<>();
        for (UUID id : realPlayerIds()) {
            if (!kept.contains(id)) {
                hidden.add(id);
            }
        }
        if (!hidden.isEmpty()) {
            packets.send(viewer, packets.relist(hidden, false));
        }
    }

    private void relistChanged(Player viewer, Set<UUID> previous, Set<UUID> kept) {
        List<UUID> shown = new ArrayList<>();
        List<UUID> hidden = new ArrayList<>();
        for (UUID id : realPlayerIds()) {
            boolean wasKept = previous.contains(id);
            boolean isKept = kept.contains(id);
            if (isKept && !wasKept) {
                shown.add(id);
            } else if (!isKept && wasKept) {
                hidden.add(id);
            }
        }
        if (!shown.isEmpty()) {
            packets.send(viewer, packets.relist(shown, true));
        }
        if (!hidden.isEmpty()) {
            packets.send(viewer, packets.relist(hidden, false));
        }
    }

    private List<UUID> realPlayerIds() {
        Collection<? extends Player> online = viewers.get();
        List<UUID> ids = new ArrayList<>(online.size());
        for (Player player : online) {
            ids.add(player.getUniqueId());
        }
        return ids;
    }

    private boolean isFiller(UUID viewerId, UUID id) {
        Set<UUID> ids = fillerIds.get(viewerId);
        return ids != null && ids.contains(id);
    }

    Predicate<UUID> suppressPredicate(UUID viewerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        return id -> !isFiller(viewerId, id);
    }

    private final class SuppressListener implements PacketListener {

        @Override
        public PacketVerdict onSend(@Nullable UUID viewerId, Object packet) {
            if (viewerId == null || !active.contains(viewerId)) {
                return PacketVerdict.pass();
            }
            try {
                Object rewritten = rewriter.forceUnlisted(packet, suppressPredicate(viewerId));
                return rewritten == null ? PacketVerdict.pass() : PacketVerdict.rewrite(rewritten);
            } catch (RuntimeException failure) {
                log.error("tablist suppress rewrite failed for " + viewerId + "; forwarding original", failure);
                return PacketVerdict.pass();
            }
        }
    }
}
