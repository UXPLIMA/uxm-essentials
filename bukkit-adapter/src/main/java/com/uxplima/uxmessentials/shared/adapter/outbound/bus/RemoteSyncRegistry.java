package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RemoteSyncRegistry {

    private final List<RemoteSyncListener> listeners = new CopyOnWriteArrayList<>();
    private final CarrierReceipts receipts = new CarrierReceipts(System::nanoTime);
    private final List<Runnable> resyncs = new CopyOnWriteArrayList<>();
    private final List<Runnable> playerCacheDrops = new CopyOnWriteArrayList<>();

    public CarrierReceipts receipts() {
        return receipts;
    }

    public void register(RemoteSyncListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void registerResync(Runnable resync) {
        resyncs.add(Objects.requireNonNull(resync, "resync"));
    }

    public void registerPlayerCacheDrop(Runnable drop) {
        playerCacheDrops.add(Objects.requireNonNull(drop, "drop"));
    }

    void resync(Consumer<RuntimeException> onFailure) {
        runAll(resyncs, onFailure);
    }

    void dropPlayerCaches(Consumer<RuntimeException> onFailure) {
        runAll(playerCacheDrops, onFailure);
    }

    private static void runAll(List<Runnable> tasks, Consumer<RuntimeException> onFailure) {
        for (Runnable task : tasks) {
            try {
                task.run();
            } catch (RuntimeException failure) {
                onFailure.accept(failure);
            }
        }
    }

    void dispatch(NetworkMessage message, FailureSink onFailure) {
        for (RemoteSyncListener listener : listeners) {
            try {
                listener.onRemoteChange(message);
            } catch (RuntimeException failure) {
                onFailure.onFailure(message, failure);
            }
        }
    }

    @FunctionalInterface
    interface FailureSink {
        void onFailure(NetworkMessage message, RuntimeException failure);
    }
}
