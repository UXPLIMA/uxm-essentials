package com.uxplima.uxmessentials.shared.application.port;

import java.time.Duration;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface Scheduler {

    void onGlobal(Runnable task);

    default void onGlobal(Runnable task, Runnable retired) {
        onGlobal(task);
    }

    void onRegion(Position position, Runnable task);

    default void onRegion(Position position, Runnable task, Runnable retired) {
        onRegion(position, task);
    }

    void onEntity(PlayerRef player, Runnable task);

    default void onEntity(PlayerRef player, Runnable task, Runnable retired) {
        onEntity(player, task);
    }

    default void laterEntity(PlayerRef player, Duration delay, Runnable task) {
        laterGlobal(delay, () -> onEntity(player, task));
    }

    default boolean onGlobalThread() {
        return false;
    }

    default boolean ownsEntity(PlayerRef player) {
        return false;
    }

    void async(Runnable task);

    void asyncAfter(Duration delay, Runnable task);

    default void laterGlobal(Duration delay, Runnable task) {
        throw new UnsupportedOperationException("laterGlobal is not implemented by this Scheduler stub; "
                + "override it in the FoliaScheduler adapter or in tests that call it");
    }

    default AutoCloseable repeatGlobal(Runnable task, Duration initialDelay, Duration period) {
        throw new UnsupportedOperationException("repeatGlobal is not implemented by this Scheduler stub; "
                + "override it in the FoliaScheduler adapter or in tests that call it");
    }
}
