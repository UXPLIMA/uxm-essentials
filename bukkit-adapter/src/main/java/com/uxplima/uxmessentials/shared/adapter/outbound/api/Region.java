package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface Region {

    void schedule(Scheduler scheduler, Runnable task);

    static Region entity(PlayerRef player) {
        return new Entity(player);
    }

    static Region at(Position position) {
        return new At(position);
    }

    static Region global() {
        return Global.INSTANCE;
    }

    record Entity(PlayerRef player) implements Region {
        public Entity {
            Objects.requireNonNull(player, "player");
        }

        @Override
        public void schedule(Scheduler scheduler, Runnable task) {
            scheduler.onEntity(player, task, () -> scheduler.onGlobal(task));
        }
    }

    record At(Position position) implements Region {
        public At {
            Objects.requireNonNull(position, "position");
        }

        @Override
        public void schedule(Scheduler scheduler, Runnable task) {
            scheduler.onRegion(position, task);
        }
    }

    enum Global implements Region {
        INSTANCE;

        @Override
        public void schedule(Scheduler scheduler, Runnable task) {
            scheduler.onGlobal(task);
        }
    }
}
