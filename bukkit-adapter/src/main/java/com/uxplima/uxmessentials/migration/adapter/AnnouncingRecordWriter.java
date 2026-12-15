package com.uxplima.uxmessentials.migration.adapter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.ImportRecord;
import com.uxplima.uxmessentials.migration.RecordOutcome;
import com.uxplima.uxmessentials.migration.RecordResult;
import com.uxplima.uxmessentials.migration.RecordWriter;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusPublisher;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.HologramChanged;
import com.uxplima.uxmessentials.shared.network.WarpChanged;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AnnouncingRecordWriter implements RecordWriter {

    static final int HOLOGRAM_BATCH = 16;

    static final Duration BATCH_GAP = Duration.ofSeconds(10);

    private final RecordWriter delegate;
    private final BusPublisher bus;
    private final Scheduler scheduler;
    private final Runnable mutesWritten;
    private final Object lock = new Object();
    private boolean storedSanction;
    private @Nullable String changedWarp;
    private final Set<String> changedHolograms = new TreeSet<>();

    public AnnouncingRecordWriter(RecordWriter delegate, BusPublisher bus, Scheduler scheduler) {
        this(delegate, bus, scheduler, () -> {});
    }

    public AnnouncingRecordWriter(RecordWriter delegate, BusPublisher bus, Scheduler scheduler, Runnable mutesWritten) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.mutesWritten = Objects.requireNonNull(mutesWritten, "mutesWritten");
    }

    @Override
    public RecordResult write(ImportRecord record, ImportOptions options) {
        RecordResult result = delegate.write(record, options);
        if (stored(result.outcome())) {
            remember(record);
        }
        return result;
    }

    public void announce() {
        String warp;
        List<String> holograms;
        boolean sanctions;
        synchronized (lock) {
            warp = changedWarp;
            holograms = new ArrayList<>(changedHolograms);
            sanctions = storedSanction;
            changedWarp = null;
            changedHolograms.clear();
            storedSanction = false;
        }
        if (sanctions) {
            mutesWritten.run();
        }
        publishFrom(holograms, 0, warp);
    }

    private void publishFrom(List<String> names, int from, @Nullable String warp) {
        int end = Math.min(from + HOLOGRAM_BATCH, names.size());
        for (int index = from; index < end; index++) {
            bus.publish(new HologramChanged(bus.serverId(), names.get(index)));
        }
        if (end < names.size()) {
            scheduler.asyncAfter(BATCH_GAP, () -> publishFrom(names, end, warp));
        } else if (warp != null) {
            bus.publish(new WarpChanged(bus.serverId(), warp));
        }
    }

    private void remember(ImportRecord record) {
        synchronized (lock) {
            if (record instanceof ImportRecord.WarpRecord warp && changedWarp == null) {
                changedWarp = warp.warp().warp().name().value();
            } else if (record instanceof ImportRecord.HologramRecord hologram) {
                changedHolograms.add(hologram.hologram().hologram().name().value());
            } else if (record instanceof ImportRecord.ModerationRecord) {
                storedSanction = true;
            }
        }
    }

    private static boolean stored(RecordOutcome outcome) {
        return outcome != RecordOutcome.SKIPPED && outcome != RecordOutcome.FAILED;
    }
}
