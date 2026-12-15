package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.RequestRegistry;
import com.uxplima.uxmessentials.teleport.domain.RequestId;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryRequestRegistry implements RequestRegistry {

    private final ConcurrentHashMap<RequestId, TeleportRequest> byId = new ConcurrentHashMap<>();
    private final boolean singleRequestDisplace;
    private final Object lock = new Object();

    public InMemoryRequestRegistry(boolean singleRequestDisplace) {
        this.singleRequestDisplace = singleRequestDisplace;
    }

    @Override
    public void store(TeleportRequest request) {
        Objects.requireNonNull(request, "request");
        synchronized (lock) {
            if (singleRequestDisplace) {
                displacePendingFor(request.target());
            }
            byId.put(request.id(), request);
        }
    }

    @Override
    public Optional<TeleportRequest> byId(RequestId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    @Override
    public List<TeleportRequest> pendingFor(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        synchronized (lock) {
            List<TeleportRequest> pending = new ArrayList<>();
            for (TeleportRequest request : byId.values()) {
                if (request.target().equals(target)) {
                    pending.add(request);
                }
            }
            pending.sort(java.util.Comparator.comparing(TeleportRequest::expiresAt));
            return List.copyOf(pending);
        }
    }

    @Override
    public Optional<TeleportRequest> outgoing(PlayerRef requester) {
        Objects.requireNonNull(requester, "requester");
        synchronized (lock) {
            return byId.values().stream()
                    .filter(request -> request.requester().equals(requester))
                    .min(java.util.Comparator.comparing(TeleportRequest::expiresAt));
        }
    }

    @Override
    public void remove(RequestId id) {
        byId.remove(Objects.requireNonNull(id, "id"));
    }

    public List<TeleportRequest> snapshot() {
        return List.copyOf(byId.values());
    }

    public void clear() {
        byId.clear();
    }

    private void displacePendingFor(PlayerRef target) {
        byId.values().removeIf(request -> request.target().equals(target));
    }
}
