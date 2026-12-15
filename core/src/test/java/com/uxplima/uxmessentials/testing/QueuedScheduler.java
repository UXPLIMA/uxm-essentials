package com.uxplima.uxmessentials.testing;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class QueuedScheduler implements Scheduler {

    private final Deque<Runnable> tasks = new ArrayDeque<>();
    private final Set<UUID> gone = new HashSet<>();
    private boolean lastFirst;

    public QueuedScheduler lastFirst() {
        lastFirst = true;
        return this;
    }

    public void leave(PlayerRef player) {
        gone.add(player.uuid());
    }

    public void runNext() {
        Runnable next = lastFirst ? tasks.pollLast() : tasks.pollFirst();
        if (next != null) {
            next.run();
        }
    }

    public void runAll() {
        while (!tasks.isEmpty()) {
            (lastFirst ? tasks.pollLast() : tasks.pollFirst()).run();
        }
    }

    @Override
    public void onGlobal(Runnable task) {
        tasks.add(task);
    }

    @Override
    public void onRegion(Position position, Runnable task) {
        tasks.add(task);
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task) {
        onEntity(player, task, () -> {});
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task, Runnable retired) {
        tasks.add(() -> (gone.contains(player.uuid()) ? retired : task).run());
    }

    @Override
    public void async(Runnable task) {
        tasks.add(task);
    }

    @Override
    public void asyncAfter(Duration delay, Runnable task) {
        tasks.add(task);
    }
}
