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

public final class ManualScheduler implements Scheduler {

    private final Deque<Runnable> async = new ArrayDeque<>();
    private final Set<UUID> gone = new HashSet<>();
    private boolean runningAsync;
    private boolean inline;
    private boolean shutDown;

    public void runAsyncInline() {
        inline = true;
    }

    public void runAsync() {
        Runnable next;
        while ((next = async.pollFirst()) != null) {
            runAsTask(next);
        }
    }

    public void runAsyncNewestFirst() {
        Runnable next;
        while ((next = async.pollLast()) != null) {
            runAsTask(next);
        }
    }

    private void runAsTask(Runnable task) {
        runningAsync = true;
        try {
            task.run();
        } finally {
            runningAsync = false;
        }
    }

    public boolean isRunningAsync() {
        return runningAsync;
    }

    public int pendingAsync() {
        return async.size();
    }

    public void shutDown() {
        shutDown = true;
    }

    public void leave(PlayerRef who) {
        gone.add(who.uuid());
    }

    public void arrive(PlayerRef who) {
        gone.remove(who.uuid());
    }

    @Override
    public void onGlobal(Runnable task) {
        task.run();
    }

    @Override
    public void onRegion(Position position, Runnable task) {
        task.run();
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task) {
        if (!gone.contains(player.uuid())) {
            onTick(task);
        }
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task, Runnable retired) {
        if (shutDown) {
            throw new IllegalStateException("plugin is disabled");
        }
        if (gone.contains(player.uuid())) {
            retired.run();
        } else {
            onTick(task);
        }
    }

    private void onTick(Runnable task) {
        boolean wasAsync = runningAsync;
        runningAsync = false;
        try {
            task.run();
        } finally {
            runningAsync = wasAsync;
        }
    }

    @Override
    public void async(Runnable task) {
        if (inline) {
            runAsTask(task);
        } else {
            async.add(task);
        }
    }

    @Override
    public void asyncAfter(Duration delay, Runnable task) {
        async.add(task);
    }
}
