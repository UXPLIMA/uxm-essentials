package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpCategoryEdits {

    private final WarpCategoryRepository categories;
    private final Scheduler scheduler;
    private final SerialWarpEdits queue;

    public WarpCategoryEdits(WarpCategoryRepository categories, Scheduler scheduler) {
        this.categories = Objects.requireNonNull(categories, "categories");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.queue = new SerialWarpEdits(scheduler);
    }

    void create(PlayerRef viewer, WarpCategory category, After after) {
        write(viewer, category.id(), after, () -> {
            categories.save(category);
            return Optional.of(category);
        });
    }

    void edit(PlayerRef viewer, String id, UnaryOperator<WarpCategory> change, After after) {
        write(viewer, id, after, () -> {
            Optional<WarpCategory> changed = categories.find(id).map(change);
            changed.ifPresent(categories::save);
            return changed;
        });
    }

    void delete(PlayerRef viewer, String id, After after) {
        write(viewer, id, after, () -> {
            categories.delete(id);
            return Optional.empty();
        });
    }

    private void write(PlayerRef viewer, String id, After after, Supplier<Optional<WarpCategory>> work) {
        queue.run("category:" + id, () -> {
            Optional<WarpCategory> shown = Optional.empty();
            boolean failed = true;
            try {
                shown = work.get();
                failed = false;
            } finally {
                if (failed) {
                    shown = stored(id);
                }
                answer(viewer, after, shown, failed);
            }
        });
    }

    private Optional<WarpCategory> stored(String id) {
        try {
            return categories.find(id);
        } catch (RuntimeException unreadable) {
            return Optional.empty();
        }
    }

    private void answer(PlayerRef viewer, After after, Optional<WarpCategory> shown, boolean failed) {
        scheduler.onEntity(viewer, () -> {
            if (failed) {
                after.failed();
            }
            shown.ifPresentOrElse(after::show, after::gone);
        });
    }

    interface After {

        void show(WarpCategory category);

        void gone();

        void failed();
    }
}
