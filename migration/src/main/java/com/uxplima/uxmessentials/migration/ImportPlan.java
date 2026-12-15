package com.uxplima.uxmessentials.migration;

import java.util.stream.Stream;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ImportPlan extends AutoCloseable {

    Stream<ImportRecord> records();

    @Override
    void close();
}
