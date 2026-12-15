package com.uxplima.uxmessentials.migration;

import org.jspecify.annotations.NullMarked;

@NullMarked
@FunctionalInterface
public interface RecordWriter {

    RecordResult write(ImportRecord record, ImportOptions options);
}
