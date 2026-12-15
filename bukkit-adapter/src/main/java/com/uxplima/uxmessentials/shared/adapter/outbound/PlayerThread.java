package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerThread {

    private PlayerThread() {}

    public static void run(Scheduler scheduler, PlayerRef player, Runnable task, Runnable retired) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(retired, "retired");
        if (scheduler.ownsEntity(player)) {
            task.run();
        } else {
            scheduler.onEntity(player, task, retired);
        }
    }
}
