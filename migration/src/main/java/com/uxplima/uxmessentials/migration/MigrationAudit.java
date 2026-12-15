package com.uxplima.uxmessentials.migration;

import java.time.Duration;

import com.uxplima.uxmessentials.migration.convert.SourceId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface MigrationAudit {

    void start(String actor, SourceId source, ImportMode mode, String sourcePath, String backup);

    void record(SourceId source, ImportRecord rec, RecordResult result);

    void finish(String actor, ImportSummary summary, Duration elapsed);
}
