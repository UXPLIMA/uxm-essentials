package com.uxplima.uxmessentials.migration.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.migration.ImportData;
import com.uxplima.uxmessentials.migration.ImportMode;
import com.uxplima.uxmessentials.migration.ImportOptions;
import com.uxplima.uxmessentials.migration.RecordWriter;
import com.uxplima.uxmessentials.migration.convert.Convert;
import com.uxplima.uxmessentials.migration.convert.SourceDescriptor;
import com.uxplima.uxmessentials.migration.convert.SourceId;
import com.uxplima.uxmessentials.migration.convert.SourceRegistry;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MigrationImportService {

    private final SourceRegistry registry;
    private final ImportData importData;
    private final AnnouncingRecordWriter liveWriter;
    private final RecordWriter dryRunWriter;
    private final ImportOptions baseOptions;
    private final Scheduler scheduler;
    private final Logger log;
    private final boolean enabled;

    public MigrationImportService(
            SourceRegistry registry,
            ImportData importData,
            AnnouncingRecordWriter liveWriter,
            RecordWriter dryRunWriter,
            ImportOptions baseOptions,
            Scheduler scheduler,
            Logger log,
            boolean enabled) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.importData = Objects.requireNonNull(importData, "importData");
        this.liveWriter = Objects.requireNonNull(liveWriter, "liveWriter");
        this.dryRunWriter = Objects.requireNonNull(dryRunWriter, "dryRunWriter");
        this.baseOptions = Objects.requireNonNull(baseOptions, "baseOptions");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.enabled = enabled;
    }

    public boolean enabled() {
        return enabled;
    }

    public List<SourceId> builtSourceIds() {
        return registry.builtIds();
    }

    public List<SourceDescriptor> builtSources() {
        return registry.describeAll();
    }

    public Optional<SourceId> resolve(String raw) {
        try {
            return registry.resolve(SourceId.of(raw)).map(Convert::id);
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    public void dispatch(String actor, SourceId source, ImportMode mode) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(mode, "mode");
        Optional<Convert> convert = registry.resolve(source);
        if (convert.isEmpty()) {
            log.warn("migration import requested for unknown source {}", source);
            return;
        }
        scheduler.async(() -> runOffTick(actor, convert.get(), mode));
    }

    private void runOffTick(String actor, Convert source, ImportMode mode) {
        ImportOptions options = mode.isDryRun() ? baseOptions.asDryRun() : baseOptions;
        RecordWriter writer = mode.isDryRun() ? dryRunWriter : liveWriter;
        try {
            importData.run(actor, source, options, writer);
        } catch (RuntimeException failure) {
            log.error("migration import failed for source " + source.id(), failure);
        } finally {
            if (!mode.isDryRun()) {
                announce(source);
            }
        }
    }

    private void announce(Convert source) {
        try {
            liveWriter.announce();
        } catch (RuntimeException failure) {
            log.error("migration import from " + source.id() + " could not tell other servers what changed", failure);
        }
    }
}
